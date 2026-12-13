package ma.emsi.ambugo.ambulance.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import ma.emsi.ambugo.ambulance.dto.AmbulanceDto;
import ma.emsi.ambugo.ambulance.dto.DemandeProcheDto;
import ma.emsi.ambugo.ambulance.dto.DisponibiliteRequest;
import ma.emsi.ambugo.ambulance.dto.EnregistrementAmbulanceRequest;
import ma.emsi.ambugo.ambulance.dto.PositionRequest;
import ma.emsi.ambugo.ambulance.service.AmbulanceService;
import ma.emsi.ambugo.ambulance.service.SelectionService;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Rôle AMBULANCIER vérifié dans SecurityConfig.
 * auth.getName() = claim "sub" du token = identifiant Keycloak de l'ambulancier connecté.
 */
@RestController
@RequestMapping("/api/ambulances")
@Tag(name = "Ambulances", description = "Ambulance de l'ambulancier connecté")
public class AmbulanceController {

    private final AmbulanceService service;
    private final SelectionService selection;

    public AmbulanceController(AmbulanceService service, SelectionService selection) {
        this.service = service;
        this.selection = selection;
    }

    @PostMapping("/moi")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Enregistrer mon ambulance")
    public AmbulanceDto enregistrer(@Valid @RequestBody EnregistrementAmbulanceRequest req, JwtAuthenticationToken auth) {
        return service.enregistrer(req, auth.getName());
    }

    @GetMapping("/moi")
    @Operation(summary = "Mon ambulance (404 si aucune)")
    public AmbulanceDto monAmbulance(JwtAuthenticationToken auth) {
        return service.monAmbulance(auth.getName());
    }

    @PutMapping("/moi/disponibilite")
    @Operation(summary = "Me déclarer disponible ou indisponible")
    public AmbulanceDto disponibilite(@Valid @RequestBody DisponibiliteRequest req, JwtAuthenticationToken auth) {
        return service.changerDisponibilite(req.disponible(), auth.getName());
    }

    @PutMapping("/moi/position")
    @Operation(summary = "Envoyer ma position actuelle (toutes les 30 s quand je suis disponible)")
    public AmbulanceDto position(@Valid @RequestBody PositionRequest req, JwtAuthenticationToken auth) {
        return service.mettreAJourPosition(req, auth.getName());
    }

    @GetMapping("/demandes-proches")
    @Operation(summary = "Les demandes proches qui m'ont été transmises")
    public List<DemandeProcheDto> demandesProches(JwtAuthenticationToken auth) {
        return selection.demandesProches(auth.getName());
    }
}
