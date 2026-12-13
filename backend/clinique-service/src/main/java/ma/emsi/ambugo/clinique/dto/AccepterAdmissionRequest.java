package ma.emsi.ambugo.clinique.dto;

import jakarta.validation.constraints.NotNull;

/** Corps de PUT .../admissions/{id}/accepter : le service qui reçoit le patient. */
public record AccepterAdmissionRequest(
        @NotNull(message = "Choisissez le service qui reçoit le patient") Long specialiteId
) {}
