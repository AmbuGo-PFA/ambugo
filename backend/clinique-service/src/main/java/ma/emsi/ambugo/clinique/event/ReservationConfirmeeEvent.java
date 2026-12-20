package ma.emsi.ambugo.clinique.event;

/** Message lu sur le topic "reservation.confirmee" (reservation-service, AMB-31). */
public record ReservationConfirmeeEvent(
        Long reservationId,
        Long demandeId,
        String nomAmbulancier
) {
    public static final String TOPIC = "reservation.confirmee";
}
