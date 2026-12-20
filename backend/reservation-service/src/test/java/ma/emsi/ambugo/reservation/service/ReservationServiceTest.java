package ma.emsi.ambugo.reservation.service;

import ma.emsi.ambugo.reservation.dto.ReservationDto;
import ma.emsi.ambugo.reservation.event.MissionTermineeEvent;
import ma.emsi.ambugo.reservation.event.ReservationConfirmeeEvent;
import ma.emsi.ambugo.reservation.model.*;
import ma.emsi.ambugo.reservation.repository.AvisRepository;
import ma.emsi.ambugo.reservation.repository.DemandeRepository;
import ma.emsi.ambugo.reservation.repository.HistoriqueStatutRepository;
import ma.emsi.ambugo.reservation.repository.OffreRepository;
import ma.emsi.ambugo.reservation.repository.ReservationRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    private static final String CLIENT = "kc-client-1";

    @Mock private ReservationRepository reservations;
    @Mock private OffreRepository offres;
    @Mock private DemandeRepository demandes;
    @Mock private HistoriqueStatutRepository historique;
    @Mock private ApplicationEventPublisher evenements;
    @Mock private AvisRepository avis;

    @InjectMocks
    private ReservationService service;

    private static Offre offre(long id, String ambulancier, String prix, boolean valable) {
        Offre o = new Offre();
        o.setId(id);
        o.setDemandeId(6L);
        o.setAmbulancierId(ambulancier);
        o.setNomAmbulancier("Youssef B.");
        o.setPrix(new BigDecimal(prix));
        o.setStatut(StatutOffre.PROPOSEE);
        o.setDateExpiration(valable ? LocalDateTime.now().plusMinutes(2) : LocalDateTime.now().minusMinutes(1));
        return o;
    }

    private static HttpStatusCode statutDe(Throwable e) {
        return ((ResponseStatusException) e).getStatusCode();
    }

    private void demande6DuClient() {
        when(demandes.findById(6L)).thenReturn(Optional.of(new Demande(6L, CLIENT, "ASSIS", null)));
    }

    @Test
    @DisplayName("Réservation : offre ACCEPTEE, autres REFUSEE, étape CONFIRMEE, événement publié")
    void reserver() {
        Offre choisie = offre(1, "amb-a", "450", true);
        Offre autre = offre(2, "amb-b", "500", true);
        when(offres.findById(1L)).thenReturn(Optional.of(choisie));
        demande6DuClient();
        when(reservations.saveAndFlush(any(Reservation.class))).thenAnswer(inv -> {
            Reservation r = inv.getArgument(0);
            r.setId(5L);
            return r;
        });
        when(offres.findByDemandeId(6L)).thenReturn(List.of(choisie, autre));
        when(historique.save(any(HistoriqueStatut.class))).thenAnswer(inv -> inv.getArgument(0));

        ReservationDto dto = service.reserver(1L, CLIENT);

        assertThat(dto.id()).isEqualTo(5L);
        assertThat(dto.statut()).isEqualTo(StatutMission.CONFIRMEE);
        assertThat(dto.prix()).isEqualByComparingTo("450");
        assertThat(dto.etapes()).hasSize(1);
        assertThat(choisie.getStatut()).isEqualTo(StatutOffre.ACCEPTEE);
        assertThat(autre.getStatut()).isEqualTo(StatutOffre.REFUSEE);

        ArgumentCaptor<ReservationConfirmeeEvent> event = ArgumentCaptor.forClass(ReservationConfirmeeEvent.class);
        verify(evenements).publishEvent(event.capture());
        assertThat(event.getValue()).isEqualTo(
                new ReservationConfirmeeEvent(5L, 6L, 1L, "amb-a", new BigDecimal("450"), "Youssef B.", null));
    }

    @Test
    @DisplayName("403 si la demande appartient à un autre client")
    void autreClient() {
        when(offres.findById(1L)).thenReturn(Optional.of(offre(1, "amb-a", "450", true)));
        demande6DuClient();

        assertThatThrownBy(() -> service.reserver(1L, "kc-client-2"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.FORBIDDEN));
        verify(reservations, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("409 si la demande est déjà réservée")
    void dejaReservee() {
        when(offres.findById(1L)).thenReturn(Optional.of(offre(1, "amb-a", "450", true)));
        demande6DuClient();
        when(reservations.existsByDemandeId(6L)).thenReturn(true);

        assertThatThrownBy(() -> service.reserver(1L, CLIENT))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.CONFLICT));
        verifyNoInteractions(evenements);
    }

    @Test
    @DisplayName("409 si l'offre a expiré")
    void offreExpiree() {
        when(offres.findById(1L)).thenReturn(Optional.of(offre(1, "amb-a", "450", false)));
        demande6DuClient();

        assertThatThrownBy(() -> service.reserver(1L, CLIENT))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.CONFLICT))
                .hasMessageContaining("plus valable");
    }

    @Test
    @DisplayName("Deux clics en même temps : la base refuse le second (UNIQUE) -> 409, rien n'est publié")
    void deuxReservationsSimultanees() {
        when(offres.findById(1L)).thenReturn(Optional.of(offre(1, "amb-a", "450", true)));
        demande6DuClient();
        when(reservations.saveAndFlush(any(Reservation.class)))
                .thenThrow(new DataIntegrityViolationException("uk demande_id"));

        assertThatThrownBy(() -> service.reserver(1L, CLIENT))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.CONFLICT));
        verifyNoInteractions(evenements);
    }

    @Test
    @DisplayName("Une réservation n'est visible que par son client et son ambulancier")
    void consulter() {
        Reservation r = new Reservation();
        r.setId(5L);
        r.setOffreId(1L);
        r.setClientId(CLIENT);
        r.setAmbulancierId("amb-a");
        when(reservations.findById(5L)).thenReturn(Optional.of(r));

        assertThatThrownBy(() -> service.consulter(5L, "quelqu-un-d-autre"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.FORBIDDEN));
    }

    private Reservation mission(StatutMission statut) {
        Reservation r = new Reservation();
        r.setId(5L);
        r.setDemandeId(6L);
        r.setOffreId(1L);
        r.setClientId(CLIENT);
        r.setAmbulancierId("amb-a");
        r.setStatut(statut);
        when(reservations.findById(5L)).thenReturn(Optional.of(r));
        return r;
    }

    @Test
    @DisplayName("Mission : passe à l'étape suivante et l'enregistre dans l'historique")
    void avancer() {
        mission(StatutMission.CONFIRMEE);
        when(reservations.saveAndFlush(any(Reservation.class))).thenAnswer(inv -> inv.getArgument(0));

        ReservationDto dto = service.avancer(5L, StatutMission.EN_ROUTE, "amb-a");

        assertThat(dto.statut()).isEqualTo(StatutMission.EN_ROUTE);
        verify(historique).save(any(HistoriqueStatut.class));
        verifyNoInteractions(evenements);
    }

    @Test
    @DisplayName("Mission : impossible de sauter une étape (409)")
    void sauterUneEtape() {
        mission(StatutMission.CONFIRMEE);

        assertThatThrownBy(() -> service.avancer(5L, StatutMission.ARRIVE, "amb-a"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.CONFLICT))
                .hasMessageContaining("EN_ROUTE");
    }

    @Test
    @DisplayName("Mission : seul son ambulancier peut la faire avancer (403)")
    void autreAmbulancier() {
        mission(StatutMission.CONFIRMEE);

        assertThatThrownBy(() -> service.avancer(5L, StatutMission.EN_ROUTE, "amb-b"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    @DisplayName("Mission : à TERMINEE, l'événement mission.terminee est publié")
    void terminer() {
        mission(StatutMission.ARRIVE);
        when(reservations.saveAndFlush(any(Reservation.class))).thenAnswer(inv -> inv.getArgument(0));

        service.avancer(5L, StatutMission.TERMINEE, "amb-a");

        ArgumentCaptor<MissionTermineeEvent> event = ArgumentCaptor.forClass(MissionTermineeEvent.class);
        verify(evenements).publishEvent(event.capture());
        assertThat(event.getValue().reservationId()).isEqualTo(5L);
        assertThat(event.getValue().demandeId()).isEqualTo(6L);
        assertThat(event.getValue().dateFin()).isNotNull();
    }

    @Test
    @DisplayName("Mission : une mission terminée ne bouge plus (409)")
    void dejaTerminee() {
        mission(StatutMission.TERMINEE);

        assertThatThrownBy(() -> service.avancer(5L, StatutMission.TERMINEE, "amb-a"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.CONFLICT));
    }
}
