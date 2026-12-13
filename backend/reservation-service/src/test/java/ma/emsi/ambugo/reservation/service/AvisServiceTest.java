package ma.emsi.ambugo.reservation.service;

import ma.emsi.ambugo.reservation.dto.AvisDto;
import ma.emsi.ambugo.reservation.dto.AvisRequest;
import ma.emsi.ambugo.reservation.dto.ResumeAvisDto;
import ma.emsi.ambugo.reservation.model.Avis;
import ma.emsi.ambugo.reservation.model.Reservation;
import ma.emsi.ambugo.reservation.model.StatutMission;
import ma.emsi.ambugo.reservation.repository.AvisRepository;
import ma.emsi.ambugo.reservation.repository.ReservationRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AvisServiceTest {

    private static final String CLIENT = "kc-client-1";

    @Mock private AvisRepository avis;
    @Mock private ReservationRepository reservations;

    @InjectMocks
    private AvisService service;

    private void mission(StatutMission statut) {
        Reservation r = new Reservation();
        r.setId(5L);
        r.setClientId(CLIENT);
        r.setAmbulancierId("amb-a");
        r.setStatut(statut);
        when(reservations.findById(5L)).thenReturn(Optional.of(r));
    }

    private static HttpStatusCode statutDe(Throwable e) {
        return ((ResponseStatusException) e).getStatusCode();
    }

    @Test
    @DisplayName("Le client note la mission terminée")
    void noter() {
        mission(StatutMission.TERMINEE);
        when(avis.saveAndFlush(any(Avis.class))).thenAnswer(inv -> inv.getArgument(0));

        AvisDto dto = service.noter(5L, new AvisRequest(5, "  Très ponctuel  "), CLIENT);

        assertThat(dto.note()).isEqualTo(5);
        assertThat(dto.commentaire()).isEqualTo("Très ponctuel");
    }

    @Test
    @DisplayName("409 tant que la mission n'est pas terminée")
    void missionEnCours() {
        mission(StatutMission.EN_ROUTE);

        assertThatThrownBy(() -> service.noter(5L, new AvisRequest(4, null), CLIENT))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.CONFLICT));
        verify(avis, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("409 si la mission a déjà été notée")
    void dejaNotee() {
        mission(StatutMission.TERMINEE);
        when(avis.existsByReservationId(5L)).thenReturn(true);

        assertThatThrownBy(() -> service.noter(5L, new AvisRequest(4, null), CLIENT))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    @DisplayName("403 si ce n'est pas le client de la réservation")
    void autreClient() {
        mission(StatutMission.TERMINEE);

        assertThatThrownBy(() -> service.noter(5L, new AvisRequest(4, null), "kc-client-2"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    @DisplayName("Résumé : moyenne arrondie à 0,1 ; aucun avis = moyenne vide et 0")
    void resume() {
        when(avis.resume("amb-a")).thenReturn(List.<Object[]>of(new Object[]{4.666, 3L}));
        when(avis.resume("amb-b")).thenReturn(List.<Object[]>of(new Object[]{null, 0L}));

        assertThat(service.resume("amb-a")).isEqualTo(new ResumeAvisDto(4.7, 3));
        assertThat(service.resume("amb-b")).isEqualTo(new ResumeAvisDto(null, 0));
    }
}
