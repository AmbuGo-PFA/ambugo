package ma.emsi.ambugo.reservation.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import ma.emsi.ambugo.reservation.dto.OffreClientDto;
import ma.emsi.ambugo.reservation.dto.OffreDto;
import ma.emsi.ambugo.reservation.dto.PropositionOffreRequest;
import ma.emsi.ambugo.reservation.service.OffreService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** auth.getName() = claim "sub" du token = identifiant Keycloak de l'utilisateur connecté. */
@RestController
@RequestMapping("/api/offres")
@Tag(name = "Offres", description = "Prix proposés librement par les ambulanciers")
public class OffreController {

    private final OffreService service;

    public OffreController(OffreService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('AMBULANCIER')")
    @Operation(summary = "Proposer mon prix pour une demande proche (valable 3 minutes)")
    public OffreDto proposer(@Valid @RequestBody PropositionOffreRequest req, JwtAuthenticationToken auth) {
        return service.proposer(req, auth.getName(), nomCourt(auth.getToken()));
    }

    @GetMapping("/mes-offres")
    @PreAuthorize("hasRole('AMBULANCIER')")
    @Operation(summary = "Mes offres envoyées")
    public List<OffreDto> mesOffres(JwtAuthenticationToken auth) {
        return service.mesOffres(auth.getName());
    }

    @GetMapping("/demande/{demandeId}")
    @PreAuthorize("hasRole('CLIENT')")
    @Operation(summary = "Comparer les offres reçues pour ma demande (tri : prix, note ou distance)")
    public List<OffreClientDto> offresDeMaDemande(@PathVariable Long demandeId,
                                                  @RequestParam(defaultValue = "prix") String tri,
                                                  JwtAuthenticationToken auth) {
        return service.offresPourClient(demandeId, auth.getName(), tri);
    }

    /** "Youssef Benali" devient "Youssef B." (comme sur les maquettes). */
    static String nomCourt(Jwt token) {
        String prenom = token.getClaimAsString("given_name");
        String nom = token.getClaimAsString("family_name");
        if (prenom == null || prenom.isBlank()) {
            return "Ambulancier";
        }
        return nom == null || nom.isBlank() ? prenom : prenom + " " + nom.charAt(0) + ".";
    }
}
