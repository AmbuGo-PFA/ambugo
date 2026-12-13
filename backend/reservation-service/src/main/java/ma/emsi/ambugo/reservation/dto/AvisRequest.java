package ma.emsi.ambugo.reservation.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Corps de POST /api/reservations/{id}/avis. */
public record AvisRequest(
        @NotNull(message = "Choisissez une note")
        @Min(value = 1, message = "La note va de 1 à 5")
        @Max(value = 5, message = "La note va de 1 à 5") Integer note,

        @Size(max = 500, message = "Commentaire trop long (500 caractères au maximum)") String commentaire
) {}
