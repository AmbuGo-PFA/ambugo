package ma.emsi.ambugo.reservation.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import ma.emsi.ambugo.reservation.dto.StatistiquesDto;
import ma.emsi.ambugo.reservation.service.StatistiquesService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Supervision", description = "Chiffres pour l'administrateur")
public class StatistiquesController {

    private final StatistiquesService service;

    public StatistiquesController(StatistiquesService service) {
        this.service = service;
    }

    @GetMapping("/api/reservations/statistiques")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Demandes, offres, réservations par statut, prix moyen, taux de réservation, note moyenne")
    public StatistiquesDto statistiques() {
        return service.statistiques();
    }
}
