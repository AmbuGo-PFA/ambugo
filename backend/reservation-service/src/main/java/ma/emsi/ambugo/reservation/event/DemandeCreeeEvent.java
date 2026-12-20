package ma.emsi.ambugo.reservation.event;

import java.time.LocalDateTime;

/**
 * Message lu sur le topic "demande.creee" (demande-service d'Adam), contrat de
 * docs/CONTEXTE-PROJET.md section 8. On n'en garde que ce qui est utile ici.
 */
public record DemandeCreeeEvent(
        Long demandeId,
        String clientId,
        String nomClient,
        Lieu depart,
        Lieu destination,
        LocalDateTime dateSouhaitee,
        String typeTransport
) {
    public static final String TOPIC = "demande.creee";

    public record Lieu(String adresse, Double lat, Double lng) {}
}
