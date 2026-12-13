package ma.emsi.ambugo.ambulance.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import ma.emsi.ambugo.ambulance.event.DemandeCreeeEvent;
import ma.emsi.ambugo.ambulance.service.SelectionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Écoute le topic "demande.creee" (demande-service d'Adam).
 * Le message est lu comme du texte puis converti ici : un message mal formé est simplement
 * ignoré (avec un log), au lieu de bloquer la lecture des messages suivants.
 */
@Component
public class EcouteurDemandes {

    private static final Logger log = LoggerFactory.getLogger(EcouteurDemandes.class);

    private final ObjectMapper json;
    private final SelectionService selection;

    public EcouteurDemandes(ObjectMapper json, SelectionService selection) {
        this.json = json;
        this.selection = selection;
    }

    @KafkaListener(topics = DemandeCreeeEvent.TOPIC, groupId = "ambulance-service")
    public void demandeCreee(String message) {
        DemandeCreeeEvent event;
        try {
            event = json.readValue(message, DemandeCreeeEvent.class);
        } catch (JsonProcessingException e) {
            log.warn("Message demande.creee illisible, ignoré : {}", message);
            return;
        }
        selection.transmettre(event);
    }
}
