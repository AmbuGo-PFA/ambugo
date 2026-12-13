package ma.emsi.ambugo.reservation.event;

import java.time.LocalDateTime;

/**
 * Message publié sur "mission.terminee" : lu par demande-service (statut TERMINEE).
 * Format IDENTIQUE au contrat de docs/CONTEXTE-PROJET.md, section 8.
 */
public record MissionTermineeEvent(
        Long reservationId,
        Long demandeId,
        String ambulancierId,
        LocalDateTime dateFin
) {
    public static final String TOPIC = "mission.terminee";
}
