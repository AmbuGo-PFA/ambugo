package ma.emsi.ambugo.ambulance.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import ma.emsi.ambugo.ambulance.event.ReservationConfirmeeEvent;
import ma.emsi.ambugo.ambulance.service.SelectionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Écoute "reservation.confirmee" : une demande réservée disparaît des « Demandes proches »
 * des autres ambulanciers (ils ne peuvent plus proposer de prix).
 */
@Component
public class EcouteurReservations {

    private static final Logger log = LoggerFactory.getLogger(EcouteurReservations.class);

    private final ObjectMapper json;
    private final SelectionService selection;

    public EcouteurReservations(ObjectMapper json, SelectionService selection) {
        this.json = json;
        this.selection = selection;
    }

    @KafkaListener(topics = ReservationConfirmeeEvent.TOPIC, groupId = "ambulance-service")
    public void reservationConfirmee(String message) {
        ReservationConfirmeeEvent event;
        try {
            event = json.readValue(message, ReservationConfirmeeEvent.class);
        } catch (JsonProcessingException e) {
            log.warn("Message reservation.confirmee illisible, ignoré : {}", message);
            return;
        }
        if (event.demandeId() != null) {
            selection.demandeReservee(event.demandeId());
        }
    }
}
