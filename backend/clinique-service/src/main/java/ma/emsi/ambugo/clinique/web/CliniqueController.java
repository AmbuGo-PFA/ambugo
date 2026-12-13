package ma.emsi.ambugo.clinique.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import ma.emsi.ambugo.clinique.dto.CliniqueDto;
import ma.emsi.ambugo.clinique.dto.FicheCliniqueRequest;
import ma.emsi.ambugo.clinique.service.CliniqueService;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Les rôles nécessaires sont vérifiés dans SecurityConfig.
 * auth.getName() = claim "sub" du token = identifiant Keycloak de l'utilisateur connecté.
 */
@RestController
@RequestMapping("/api/cliniques")
@Tag(name = "Cliniques", description = "Cliniques privées partenaires")
public class CliniqueController {

    private final CliniqueService service;

    public CliniqueController(CliniqueService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Liste des cliniques (tout utilisateur connecté)")
    public List<CliniqueDto> lister() {
        return service.lister();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détail d'une clinique (tout utilisateur connecté)")
    public CliniqueDto consulter(@PathVariable Long id) {
        return service.consulter(id);
    }

    @PostMapping("/ma-clinique")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer la fiche de ma clinique (gestionnaire)")
    public CliniqueDto creer(@Valid @RequestBody FicheCliniqueRequest req, JwtAuthenticationToken auth) {
        return service.creer(req, auth.getName());
    }

    @GetMapping("/ma-clinique")
    @Operation(summary = "Ma clinique (gestionnaire, 404 si aucune)")
    public CliniqueDto maClinique(JwtAuthenticationToken auth) {
        return service.maClinique(auth.getName());
    }

    @PutMapping("/ma-clinique")
    @Operation(summary = "Modifier la fiche de ma clinique (gestionnaire)")
    public CliniqueDto modifier(@Valid @RequestBody FicheCliniqueRequest req, JwtAuthenticationToken auth) {
        return service.modifier(req, auth.getName());
    }
}
