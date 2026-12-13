package ma.emsi.ambugo.ambulance.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import ma.emsi.ambugo.ambulance.dto.StatistiquesAmbulancesDto;
import ma.emsi.ambugo.ambulance.service.StatistiquesService;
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

    @GetMapping("/api/ambulances/statistiques")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Nombre d'ambulances : total, disponibles, en ligne, par type")
    public StatistiquesAmbulancesDto statistiques() {
        return service.statistiques();
    }
}
