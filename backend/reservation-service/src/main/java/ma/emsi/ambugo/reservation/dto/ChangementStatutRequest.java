package ma.emsi.ambugo.reservation.dto;

import jakarta.validation.constraints.NotNull;
import ma.emsi.ambugo.reservation.model.StatutMission;

/** Corps de PUT /api/reservations/{id}/statut : l'étape suivante de la mission. */
public record ChangementStatutRequest(@NotNull(message = "Indiquez la nouvelle étape") StatutMission statut) {}
