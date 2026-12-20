package ma.emsi.ambugo.reservation.event;

import java.math.BigDecimal;

/**
 * Message publié sur "reservation.confirmee" : lu par demande-service (statut CONFIRMEE)
 * et par clinique-service (demande d'admission). Format IDENTIQUE au contrat de
 * docs/CONTEXTE-PROJET.md, section 8 : toute modification se décide avec Adam.
 */
public record ReservationConfirmeeEvent(
        Long reservationId,
        Long demandeId,
        Long offreId,
        String ambulancierId,
        BigDecimal prix,
        String nomAmbulancier,
        String nomClient
) {
    public static final String TOPIC = "reservation.confirmee";
}
