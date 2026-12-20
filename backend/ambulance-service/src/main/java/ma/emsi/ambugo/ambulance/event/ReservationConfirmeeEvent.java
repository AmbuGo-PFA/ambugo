package ma.emsi.ambugo.ambulance.event;

/** Message lu sur "reservation.confirmee" (reservation-service). On n'en garde que la demande. */
public record ReservationConfirmeeEvent(
        Long reservationId,
        Long demandeId
) {
    public static final String TOPIC = "reservation.confirmee";
}
