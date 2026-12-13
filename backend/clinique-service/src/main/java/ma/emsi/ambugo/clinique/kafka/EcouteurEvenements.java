package ma.emsi.ambugo.clinique.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import ma.emsi.ambugo.clinique.event.DemandeCreeeEvent;
import ma.emsi.ambugo.clinique.event.ReservationConfirmeeEvent;
import ma.emsi.ambugo.clinique.service.AdmissionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * AMB-37 : clinique-service écoute deux topics.
 * - demande.creee : on garde les demandes dont la destination est une clinique AmbuGo ;
 * - reservation.confirmee : le client a choisi un ambulancier, la clinique reçoit l'admission.
 * Groupe "clinique-service" : il reçoit tous les messages, en plus des autres services.
 */
@Component
public class EcouteurEvenements {

    private static final Logger log = LoggerFactory.getLogger(EcouteurEvenements.class);

    private final ObjectMapper json;
    private final AdmissionService admissions;

    public EcouteurEvenements(ObjectMapper json, AdmissionService admissions) {
        this.json = json;
        this.admissions = admissions;
    }

    @KafkaListener(topics = DemandeCreeeEvent.TOPIC, groupId = "clinique-service")
    public void demandeCreee(String message) {
        DemandeCreeeEvent e = lire(message, DemandeCreeeEvent.class);
        if (e == null || e.demandeId() == null) {
            log.warn("demande.creee illisible ou incomplet, ignoré : {}", message);
            return;
        }
        admissions.demandeRecue(e);
    }

    @KafkaListener(topics = ReservationConfirmeeEvent.TOPIC, groupId = "clinique-service")
    public void reservationConfirmee(String message) {
        ReservationConfirmeeEvent e = lire(message, ReservationConfirmeeEvent.class);
        if (e == null || e.demandeId() == null) {
            log.warn("reservation.confirmee illisible ou incomplet, ignoré : {}", message);
            return;
        }
        admissions.reservationRecue(e);
    }

    private <T> T lire(String message, Class<T> type) {
        try {
            return json.readValue(message, type);
        } catch (JsonProcessingException ex) {
            return null;
        }
    }
}
