package ma.emsi.ambugo.clinique.dto;

import jakarta.validation.constraints.*;

/** Corps de POST et PUT /api/cliniques/ma-clinique/specialites. */
public record SpecialiteRequest(
        @NotBlank(message = "Le nom de la spécialité est obligatoire")
        @Size(max = 100, message = "Le nom de la spécialité est trop long") String nom,

        @NotNull(message = "Le nombre total de lits est obligatoire")
        @Min(value = 0, message = "Le nombre de lits ne peut pas être négatif")
        @Max(value = 5000, message = "Le nombre de lits est trop grand") Integer litsTotal,

        @NotNull(message = "Le nombre de lits libres est obligatoire")
        @Min(value = 0, message = "Le nombre de lits libres ne peut pas être négatif") Integer litsLibres
) {}
