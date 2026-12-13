package ma.emsi.ambugo.demande.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import ma.emsi.ambugo.demande.event.MissionTermineeEvent;
import ma.emsi.ambugo.demande.event.ReservationConfirmeeEvent;
import ma.emsi.ambugo.demande.service.DemandeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Écoute reservation-service pour garder le statut de la demande à jour :
 * - reservation.confirmee : le client a choisi une offre, la demande passe à CONFIRMEE ;
 * - mission.terminee : l'ambulancier a fini, la demande passe à TERMINEE.
 * Le message est lu comme du texte : un message mal formé est ignoré (avec un log)
 * au lieu de bloquer les suivants.
 */
@Component
public class EcouteurReservations {

    private static final Logger log = LoggerFactory.getLogger(EcouteurReservations.class);

    private final ObjectMapper json;
    private final DemandeService demandes;

    public EcouteurReservations(ObjectMapper json, DemandeService demandes) {
        this.json = json;
        this.demandes = demandes;
    }

    @KafkaListener(topics = ReservationConfirmeeEvent.TOPIC, groupId = "demande-service")
    public void reservationConfirmee(String message) {
        ReservationConfirmeeEvent e = lire(message, ReservationConfirmeeEvent.class);
        if (e == null || e.demandeId() == null) {
            log.warn("reservation.confirmee illisible ou incomplet, ignoré : {}", message);
            return;
        }
        demandes.reservationConfirmee(e.demandeId());
    }

    @KafkaListener(topics = MissionTermineeEvent.TOPIC, groupId = "demande-service")
    public void missionTerminee(String message) {
        MissionTermineeEvent e = lire(message, MissionTermineeEvent.class);
        if (e == null || e.demandeId() == null) {
            log.warn("mission.terminee illisible ou incomplet, ignoré : {}", message);
            return;
        }
        demandes.missionTerminee(e.demandeId());
    }

    private <T> T lire(String message, Class<T> type) {
        try {
            return json.readValue(message, type);
        } catch (JsonProcessingException ex) {
            return null;
        }
    }
}
