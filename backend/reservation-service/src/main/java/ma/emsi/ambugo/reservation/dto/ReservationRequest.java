package ma.emsi.ambugo.reservation.dto;

import jakarta.validation.constraints.NotNull;

/** Corps de POST /api/reservations : l'offre choisie par le client. */
public record ReservationRequest(@NotNull(message = "Choisissez une offre") Long offreId) {}
