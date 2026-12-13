package ma.emsi.ambugo.demande.event;

import java.math.BigDecimal;

/** Message du topic reservation.confirmee, envoyé par reservation-service (contrat §8). */
public record ReservationConfirmeeEvent(
        Long reservationId,
        Long demandeId,
        Long offreId,
        String ambulancierId,
        BigDecimal prix
) {
    public static final String TOPIC = "reservation.confirmee";
}
