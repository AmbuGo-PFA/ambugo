package ma.emsi.ambugo.clinique.dto;

import jakarta.validation.constraints.*;

/**
 * Corps de POST et PUT /api/cliniques/ma-clinique. Pas de gestionnaireId :
 * le gestionnaire est toujours pris dans le token.
 */
public record FicheCliniqueRequest(
        @NotBlank(message = "Le nom de la clinique est obligatoire")
        @Size(max = 150, message = "Le nom de la clinique est trop long") String nom,

        @NotBlank(message = "L'adresse est obligatoire")
        @Size(max = 255, message = "L'adresse est trop longue") String adresse,

        @NotNull(message = "La position de la clinique est obligatoire")
        @DecimalMin(value = "-90", message = "Latitude invalide")
        @DecimalMax(value = "90", message = "Latitude invalide") Double lat,

        @NotNull(message = "La position de la clinique est obligatoire")
        @DecimalMin(value = "-180", message = "Longitude invalide")
        @DecimalMax(value = "180", message = "Longitude invalide") Double lng,

        @Size(max = 30, message = "Le numéro de téléphone est trop long") String telephone
) {}
