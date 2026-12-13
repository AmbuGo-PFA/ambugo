package ma.emsi.ambugo.demande.event;

import java.time.LocalDateTime;

/** Message du topic mission.terminee, envoyé par reservation-service (contrat §8). */
public record MissionTermineeEvent(
        Long reservationId,
        Long demandeId,
        String ambulancierId,
        LocalDateTime dateFin
) {
    public static final String TOPIC = "mission.terminee";
}
