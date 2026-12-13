package ma.emsi.ambugo.ambulance.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/**
 * Corps de PUT /api/ambulances/moi/position.
 * Envoyé par l'écran de l'ambulancier toutes les 30 secondes quand il est disponible
 * (navigator.geolocation du navigateur).
 */
public record PositionRequest(
        @NotNull(message = "La latitude est obligatoire")
        @DecimalMin(value = "-90.0", message = "Latitude invalide")
        @DecimalMax(value = "90.0", message = "Latitude invalide") Double lat,

        @NotNull(message = "La longitude est obligatoire")
        @DecimalMin(value = "-180.0", message = "Longitude invalide")
        @DecimalMax(value = "180.0", message = "Longitude invalide") Double lng
) {}
