package ma.emsi.ambugo.clinique.dto;

import jakarta.validation.constraints.Size;

/** Corps de PUT .../admissions/{id}/refuser : le motif est facultatif. */
public record RefuserAdmissionRequest(
        @Size(max = 255, message = "Le motif ne doit pas dépasser 255 caractères") String motif
) {}
