package ma.emsi.ambugo.reservation.kafka;

import ma.emsi.ambugo.reservation.event.MissionTermineeEvent;
import ma.emsi.ambugo.reservation.event.ReservationConfirmeeEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Envoie les événements sur Kafka seulement APRÈS l'enregistrement en base (après le commit) :
 * on n'annonce jamais une réservation qui aurait finalement été annulée par une erreur.
 */
@Component
public class PublicateurEvenements {

    private static final Logger log = LoggerFactory.getLogger(PublicateurEvenements.class);

    private final KafkaTemplate<String, Object> kafka;

    public PublicateurEvenements(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    @TransactionalEventListener
    public void reservationConfirmee(ReservationConfirmeeEvent event) {
        // clé = id de la demande, comme demande.creee : les messages d'une même demande restent dans l'ordre
        kafka.send(ReservationConfirmeeEvent.TOPIC, String.valueOf(event.demandeId()), event)
                .whenComplete((resultat, erreur) -> {
                    if (erreur != null) {
                        log.error("Échec de l'envoi de reservation.confirmee pour la demande {}", event.demandeId(), erreur);
                    } else {
                        log.info("reservation.confirmee envoyé pour la demande {}", event.demandeId());
                    }
                });
    }

    @TransactionalEventListener
    public void missionTerminee(MissionTermineeEvent event) {
        kafka.send(MissionTermineeEvent.TOPIC, String.valueOf(event.demandeId()), event)
                .whenComplete((resultat, erreur) -> {
                    if (erreur != null) {
                        log.error("Échec de l'envoi de mission.terminee pour la demande {}", event.demandeId(), erreur);
                    } else {
                        log.info("mission.terminee envoyé pour la demande {}", event.demandeId());
                    }
                });
    }
}
