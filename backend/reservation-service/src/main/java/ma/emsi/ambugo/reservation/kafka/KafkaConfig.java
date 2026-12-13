package ma.emsi.ambugo.reservation.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import ma.emsi.ambugo.reservation.event.MissionTermineeEvent;
import ma.emsi.ambugo.reservation.event.ReservationConfirmeeEvent;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JsonSerializer;

@Configuration
public class KafkaConfig {

    /**
     * Envoi en JSON avec l'ObjectMapper de Spring Boot (dates au format "2026-12-10T10:45:00"),
     * sans en-tête de type Java : les autres services ont leurs propres classes.
     * Même réglage que demande-service.
     */
    @Bean
    ProducerFactory<String, Object> producerFactory(KafkaProperties proprietes, ObjectMapper objectMapper) {
        JsonSerializer<Object> json = new JsonSerializer<>(objectMapper);
        json.setAddTypeInfo(false);
        return new DefaultKafkaProducerFactory<>(proprietes.buildProducerProperties(null), new StringSerializer(), json);
    }

    @Bean
    KafkaTemplate<String, Object> kafkaTemplate(ProducerFactory<String, Object> producerFactory) {
        return new KafkaTemplate<>(producerFactory);
    }

    @Bean
    NewTopic topicReservationConfirmee() {
        return TopicBuilder.name(ReservationConfirmeeEvent.TOPIC).partitions(1).replicas(1).build();
    }

    @Bean
    NewTopic topicMissionTerminee() {
        return TopicBuilder.name(MissionTermineeEvent.TOPIC).partitions(1).replicas(1).build();
    }
}
