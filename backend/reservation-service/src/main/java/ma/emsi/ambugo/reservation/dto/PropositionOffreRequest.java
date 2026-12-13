package ma.emsi.ambugo.reservation.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Corps de POST /api/offres. L'ambulancier est pris dans le token, jamais dans le corps. */
public record PropositionOffreRequest(
        @NotNull(message = "La demande est obligatoire") Long demandeId,

        @NotNull(message = "Le prix est obligatoire")
        @DecimalMin(value = "1.00", message = "Le prix doit être d'au moins 1 MAD")
        @DecimalMax(value = "100000.00", message = "Prix trop élevé")
        @Digits(integer = 8, fraction = 2, message = "Prix invalide (2 décimales au maximum)") BigDecimal prix,

        @Size(max = 255, message = "Message trop long (255 caractères au maximum)") String message
) {}
