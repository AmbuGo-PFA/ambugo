package ma.emsi.ambugo.reservation.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import ma.emsi.ambugo.reservation.dto.ChangementStatutRequest;
import ma.emsi.ambugo.reservation.dto.ReservationDto;
import ma.emsi.ambugo.reservation.dto.ReservationRequest;
import ma.emsi.ambugo.reservation.service.ReservationService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reservations")
@Tag(name = "Réservations", description = "Offre choisie par le client, puis suivi de la mission")
public class ReservationController {

    private final ReservationService service;

    public ReservationController(ReservationService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CLIENT')")
    @Operation(summary = "Réserver l'offre choisie (409 si la demande est déjà réservée)")
    public ReservationDto reserver(@Valid @RequestBody ReservationRequest req, JwtAuthenticationToken auth) {
        return service.reserver(req.offreId(), auth.getName());
    }

    @GetMapping("/mes-reservations")
    @PreAuthorize("hasRole('CLIENT')")
    @Operation(summary = "Mes réservations (client)")
    public List<ReservationDto> mesReservations(JwtAuthenticationToken auth) {
        return service.mesReservations(auth.getName());
    }

    @GetMapping("/missions")
    @PreAuthorize("hasRole('AMBULANCIER')")
    @Operation(summary = "Mes missions (ambulancier)")
    public List<ReservationDto> missions(JwtAuthenticationToken auth) {
        return service.missions(auth.getName());
    }

    @GetMapping("/recentes")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Les 20 dernières réservations (administrateur)")
    public List<ReservationDto> recentes() {
        return service.recentes();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détail d'une réservation, avec ses étapes (son client ou son ambulancier)")
    public ReservationDto consulter(@PathVariable Long id, JwtAuthenticationToken auth) {
        return service.consulter(id, auth.getName());
    }

    @PutMapping("/{id}/statut")
    @PreAuthorize("hasRole('AMBULANCIER')")
    @Operation(summary = "Passer ma mission à l'étape suivante (EN_ROUTE, PRIS_EN_CHARGE, ARRIVE, TERMINEE)")
    public ReservationDto avancer(@PathVariable Long id, @Valid @RequestBody ChangementStatutRequest req,
                                  JwtAuthenticationToken auth) {
        return service.avancer(id, req.statut(), auth.getName());
    }
}
