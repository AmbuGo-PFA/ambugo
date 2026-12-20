package ma.emsi.ambugo.demande.event;

import ma.emsi.ambugo.demande.model.DemandeTransport;
import ma.emsi.ambugo.demande.model.TypeTransport;

import java.time.LocalDateTime;

/**
 * Message publié sur le topic "demande.creee" (lu par ambulance-service).
 * Le format doit rester IDENTIQUE au contrat de docs/CONTEXTE-PROJET.md, section 8 :
 * toute modification se décide avec Mohamed.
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

    public static DemandeCreeeEvent de(DemandeTransport d) {
        return new DemandeCreeeEvent(
                d.getId(),
                d.getClientId(),
                d.getNomClient(),
                new Lieu(d.getAdresseDepart(), d.getLatDepart(), d.getLngDepart()),
                new Lieu(d.getAdresseDestination(), d.getLatDestination(), d.getLngDestination()),
                d.getCliniqueId(),
                d.getDateSouhaitee(),
                d.getTypeTransport());
    }
}
