package ma.emsi.ambugo.demande.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import ma.emsi.ambugo.demande.dto.CreationDemandeRequest;
import ma.emsi.ambugo.demande.dto.DemandeDto;
import ma.emsi.ambugo.demande.service.DemandeService;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Les rôles nécessaires sont vérifiés dans SecurityConfig.
 * auth.getName() = claim "sub" du token = identifiant Keycloak de l'utilisateur connecté.
 */
@RestController
@RequestMapping("/api/demandes")
@Tag(name = "Demandes", description = "Demandes de transport des clients")
public class DemandeController {

    private final DemandeService service;

    public DemandeController(DemandeService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer une demande de transport (client)")
    public DemandeDto creer(@Valid @RequestBody CreationDemandeRequest req, JwtAuthenticationToken auth) {
        return service.creer(req, auth.getName(), nomComplet(auth));
    }

    /** "Prénom Nom" depuis le token Keycloak (null s'il manque). */
    static String nomComplet(JwtAuthenticationToken auth) {
        String prenom = auth.getToken().getClaimAsString("given_name");
        String nom = auth.getToken().getClaimAsString("family_name");
        String complet = ((prenom == null ? "" : prenom) + " " + (nom == null ? "" : nom)).trim();
        return complet.isEmpty() ? null : complet;
    }

    @GetMapping("/mes-demandes")
    @Operation(summary = "Mes demandes, la plus récente en premier (client)")
    public List<DemandeDto> mesDemandes(JwtAuthenticationToken auth) {
        return service.mesDemandes(auth.getName());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détail d'une demande (client propriétaire ou ambulancier)")
    public DemandeDto consulter(@PathVariable Long id, JwtAuthenticationToken auth) {
        boolean estAmbulancier = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_AMBULANCIER"));
        return service.consulter(id, auth.getName(), estAmbulancier);
    }

    @PutMapping("/{id}/annuler")
    @Operation(summary = "Annuler une demande en attente d'offres (client propriétaire)")
    public DemandeDto annuler(@PathVariable Long id, JwtAuthenticationToken auth) {
        return service.annuler(id, auth.getName());
    }
}
