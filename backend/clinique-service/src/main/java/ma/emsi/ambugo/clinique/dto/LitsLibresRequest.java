package ma.emsi.ambugo.clinique.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Corps de PATCH .../specialites/{id}/lits-libres : les boutons - et + de l'écran. */
public record LitsLibresRequest(
        @NotNull(message = "Le nombre de lits libres est obligatoire")
        @Min(value = 0, message = "Le nombre de lits libres ne peut pas être négatif") Integer litsLibres
) {}
