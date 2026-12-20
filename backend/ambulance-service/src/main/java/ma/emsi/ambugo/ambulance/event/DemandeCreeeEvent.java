package ma.emsi.ambugo.ambulance.event;

import ma.emsi.ambugo.ambulance.model.TypeTransport;

import java.time.LocalDateTime;

/**
 * Message lu sur le topic "demande.creee" (publié par demande-service d'Adam).
 * Même format que le contrat de docs/CONTEXTE-PROJET.md, section 8.
 */
public record DemandeCreeeEvent(
        Long demandeId,
        String clientId,
        String nomClient,
        Lieu depart,
        Lieu destination,
        Long cliniqueId,
        LocalDateTime dateSouhaitee,
        TypeTransport typeTransport
) {
    public static final String TOPIC = "demande.creee";

    public record Lieu(String adresse, Double lat, Double lng) {}
}
