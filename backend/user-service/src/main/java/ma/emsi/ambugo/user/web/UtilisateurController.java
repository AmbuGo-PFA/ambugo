package ma.emsi.ambugo.user.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import ma.emsi.ambugo.user.dto.InscriptionRequest;
import ma.emsi.ambugo.user.dto.ContactDto;
import ma.emsi.ambugo.user.dto.UtilisateurDto;
import ma.emsi.ambugo.user.service.UtilisateurService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Utilisateurs", description = "Inscription, profil et validation des comptes")
public class UtilisateurController {

    private final UtilisateurService service;

    public UtilisateurController(UtilisateurService service) {
        this.service = service;
    }

    @PostMapping("/inscription")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer un compte (client, ambulancier ou clinique)")
    public UtilisateurDto inscription(@Valid @RequestBody InscriptionRequest req) {
        return service.inscrire(req);
    }

    @GetMapping("/me")
    @Operation(summary = "Profil de l'utilisateur connecté")
    public UtilisateurDto moi(@AuthenticationPrincipal Jwt jwt) {
        return service.moi(jwt);
    }

    @GetMapping("/contacts")
    @Operation(summary = "Nom et téléphone de plusieurs utilisateurs (ids Keycloak séparés par des virgules, 50 max)")
    public List<ContactDto> contacts(@RequestParam List<String> ids) {
        return service.contacts(ids);
    }

    @GetMapping("/admin/en-attente")
    @Operation(summary = "Ambulanciers et cliniques en attente de validation (admin)")
    public List<UtilisateurDto> enAttente() {
        return service.enAttente();
    }

    @PutMapping("/admin/{id}/valider")
    @Operation(summary = "Valider un compte (admin)")
    public UtilisateurDto valider(@PathVariable Long id) {
        return service.valider(id);
    }

    @PutMapping("/admin/{id}/refuser")
    @Operation(summary = "Refuser un compte (admin)")
    public UtilisateurDto refuser(@PathVariable Long id) {
        return service.refuser(id);
    }
}
