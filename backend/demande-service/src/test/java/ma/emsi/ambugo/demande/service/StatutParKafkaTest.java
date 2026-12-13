package ma.emsi.ambugo.demande.service;

import ma.emsi.ambugo.demande.model.DemandeTransport;
import ma.emsi.ambugo.demande.model.StatutDemande;
import ma.emsi.ambugo.demande.repository.DemandeTransportRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/** Statut de la demande mis à jour par les événements de reservation-service. */
@ExtendWith(MockitoExtension.class)
class StatutParKafkaTest {

    private static final String CLIENT = "kc-client-1";

    @Mock private DemandeTransportRepository repo;
    @Mock private ApplicationEventPublisher evenements;

    @InjectMocks
    private DemandeService service;

    private DemandeTransport demande(StatutDemande statut) {
        DemandeTransport d = new DemandeTransport();
        d.setId(12L);
        d.setClientId(CLIENT);
        d.setStatut(statut);
        when(repo.findById(12L)).thenReturn(Optional.of(d));
        return d;
    }

    @Test
    @DisplayName("reservation.confirmee : la demande en attente passe à CONFIRMEE")
    void confirmee() {
        DemandeTransport d = demande(StatutDemande.EN_ATTENTE_OFFRES);

        service.reservationConfirmee(12L);

        assertThat(d.getStatut()).isEqualTo(StatutDemande.CONFIRMEE);
    }

    @Test
    @DisplayName("Une demande confirmée ne peut plus être annulée (409)")
    void plusAnnulable() {
        DemandeTransport d = demande(StatutDemande.EN_ATTENTE_OFFRES);
        service.reservationConfirmee(12L);

        assertThatThrownBy(() -> service.annuler(12L, CLIENT))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT));
        assertThat(d.getStatut()).isEqualTo(StatutDemande.CONFIRMEE);
    }

    @Test
    @DisplayName("reservation.confirmee sur une demande annulée : on ne touche à rien")
    void dejaAnnulee() {
        DemandeTransport d = demande(StatutDemande.ANNULEE);

        service.reservationConfirmee(12L);

        assertThat(d.getStatut()).isEqualTo(StatutDemande.ANNULEE);
    }

    @Test
    @DisplayName("mission.terminee : la demande passe à TERMINEE")
    void terminee() {
        DemandeTransport d = demande(StatutDemande.CONFIRMEE);

        service.missionTerminee(12L);

        assertThat(d.getStatut()).isEqualTo(StatutDemande.TERMINEE);
    }

    @Test
    @DisplayName("Demande inconnue : le message est ignoré sans erreur")
    void inconnue() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        service.reservationConfirmee(99L);
        service.missionTerminee(99L);
    }
}
