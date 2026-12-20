package ma.emsi.ambugo.reservation.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import ma.emsi.ambugo.reservation.event.DemandeCreeeEvent;
import ma.emsi.ambugo.reservation.model.Demande;
import ma.emsi.ambugo.reservation.repository.DemandeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Garde une copie locale de chaque demande (id + client), pour vérifier ensuite que
 * c'est bien le client propriétaire qui consulte les offres et réserve.
 * Groupe "reservation-service" : il reçoit TOUS les messages, en plus d'ambulance-service.
 */
@Component
public class EcouteurDemandes {

    private static final Logger log = LoggerFactory.getLogger(EcouteurDemandes.class);

    private final ObjectMapper json;
    private final DemandeRepository demandes;

    public EcouteurDemandes(ObjectMapper json, DemandeRepository demandes) {
        this.json = json;
        this.demandes = demandes;
    }

    @KafkaListener(topics = DemandeCreeeEvent.TOPIC, groupId = "reservation-service")
    @Transactional
    public void demandeCreee(String message) {
        DemandeCreeeEvent e;
        try {
            e = json.readValue(message, DemandeCreeeEvent.class);
        } catch (JsonProcessingException ex) {
            log.warn("Message demande.creee illisible, ignoré : {}", message);
            return;
        }
        if (e.demandeId() == null || e.clientId() == null) {
            log.warn("demande.creee incomplet, ignoré : {}", message);
            return;
        }
        if (demandes.existsById(e.demandeId())) {
            return; // message reçu deux fois
        }
        demandes.save(new Demande(e.demandeId(), e.clientId(), e.nomClient(),
                e.depart() != null ? e.depart().adresse() : null,
                e.destination() != null ? e.destination().adresse() : null,
                e.typeTransport(), e.dateSouhaitee()));
        log.info("Demande {} enregistrée (client {})", e.demandeId(), e.clientId());
    }
}
