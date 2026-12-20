package ma.emsi.ambugo.clinique.event;

import java.time.LocalDateTime;

/**
 * Message lu sur le topic "demande.creee" (demande-service), contrat de docs/CONTEXTE-PROJET.md.
 * On n'en garde que ce qui est utile à la clinique.
 */
public record DemandeCreeeEvent(
        Long demandeId,
        String clientId,
        String nomClient,
        Lieu depart,
        Long cliniqueId,
        LocalDateTime dateSouhaitee,
        String typeTransport
) {
    public static final String TOPIC = "demande.creee";

    public record Lieu(String adresse, Double lat, Double lng) {}
}
