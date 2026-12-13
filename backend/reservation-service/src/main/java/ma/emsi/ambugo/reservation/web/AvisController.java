package ma.emsi.ambugo.reservation.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import ma.emsi.ambugo.reservation.dto.AvisDto;
import ma.emsi.ambugo.reservation.dto.AvisRequest;
import ma.emsi.ambugo.reservation.dto.ResumeAvisDto;
import ma.emsi.ambugo.reservation.service.AvisService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "Avis", description = "Notes des clients sur les ambulanciers")
public class AvisController {

    private final AvisService service;

    public AvisController(AvisService service) {
        this.service = service;
    }

    @PostMapping("/api/reservations/{id}/avis")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CLIENT')")
    @Operation(summary = "Noter l'ambulancier de 1 à 5 après la mission (une seule fois)")
    public AvisDto noter(@PathVariable Long id, @Valid @RequestBody AvisRequest req, JwtAuthenticationToken auth) {
        return service.noter(id, req, auth.getName());
    }

    @GetMapping("/api/avis/ambulancier/{ambulancierId}/resume")
    @Operation(summary = "Note moyenne et nombre d'avis d'un ambulancier")
    public ResumeAvisDto resume(@PathVariable String ambulancierId) {
        return service.resume(ambulancierId);
    }
}
