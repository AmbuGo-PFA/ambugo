package ma.emsi.ambugo.ambulance.dto;

import jakarta.validation.constraints.NotNull;

/** Corps de PUT /api/ambulances/moi/disponibilite. */
public record DisponibiliteRequest(
        @NotNull(message = "Indiquez si vous êtes disponible (true ou false)") Boolean disponible
) {}
