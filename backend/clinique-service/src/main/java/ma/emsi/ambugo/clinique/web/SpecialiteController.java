package ma.emsi.ambugo.clinique.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import ma.emsi.ambugo.clinique.dto.LitsLibresRequest;
import ma.emsi.ambugo.clinique.dto.SpecialiteDto;
import ma.emsi.ambugo.clinique.dto.SpecialiteRequest;
import ma.emsi.ambugo.clinique.service.SpecialiteService;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Réservé au gestionnaire : /api/cliniques/ma-clinique/** est protégé dans SecurityConfig. */
@RestController
@RequestMapping("/api/cliniques/ma-clinique/specialites")
@Tag(name = "Lits et spécialités", description = "Le gestionnaire gère les lits de sa clinique (AMB-34)")
public class SpecialiteController {

    private final SpecialiteService service;

    public SpecialiteController(SpecialiteService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Les spécialités de ma clinique")
    public List<SpecialiteDto> lister(JwtAuthenticationToken auth) {
        return service.lister(auth.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ajouter une spécialité (409 si elle existe déjà)")
    public SpecialiteDto ajouter(@Valid @RequestBody SpecialiteRequest req, JwtAuthenticationToken auth) {
        return service.ajouter(req, auth.getName());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier une spécialité (nom et lits)")
    public SpecialiteDto modifier(@PathVariable Long id, @Valid @RequestBody SpecialiteRequest req,
                                  JwtAuthenticationToken auth) {
        return service.modifier(id, req, auth.getName());
    }

    @PatchMapping("/{id}/lits-libres")
    @Operation(summary = "Changer seulement le nombre de lits libres (boutons - et +)")
    public SpecialiteDto changerLitsLibres(@PathVariable Long id, @Valid @RequestBody LitsLibresRequest req,
                                           JwtAuthenticationToken auth) {
        return service.changerLitsLibres(id, req.litsLibres(), auth.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une spécialité")
    public void supprimer(@PathVariable Long id, JwtAuthenticationToken auth) {
        service.supprimer(id, auth.getName());
    }
}
