package ma.emsi.ambugo.reservation.service;

import ma.emsi.ambugo.reservation.dto.StatistiquesDto;
import ma.emsi.ambugo.reservation.model.Avis;
import ma.emsi.ambugo.reservation.model.Reservation;
import ma.emsi.ambugo.reservation.model.StatutMission;
import ma.emsi.ambugo.reservation.repository.AvisRepository;
import ma.emsi.ambugo.reservation.repository.DemandeRepository;
import ma.emsi.ambugo.reservation.repository.OffreRepository;
import ma.emsi.ambugo.reservation.repository.ReservationRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatistiquesServiceTest {

    @Mock private DemandeRepository demandes;
    @Mock private OffreRepository offres;
    @Mock private ReservationRepository reservations;
    @Mock private AvisRepository avis;

    @InjectMocks
    private StatistiquesService service;

    private static Reservation reservation(StatutMission statut, String prix) {
        Reservation r = new Reservation();
        r.setStatut(statut);
        r.setPrix(new BigDecimal(prix));
        return r;
    }

    @Test
    @DisplayName("Calcule les chiffres de supervision")
    void statistiques() {
        when(demandes.count()).thenReturn(4L);
        when(offres.count()).thenReturn(9L);
        when(reservations.findAll()).thenReturn(List.of(
                reservation(StatutMission.TERMINEE, "300"),
                reservation(StatutMission.EN_ROUTE, "200")));
        when(avis.findAll()).thenReturn(List.of(
                new Avis(1L, "c1", "a1", 5, null),
                new Avis(2L, "c2", "a1", 4, null)));

        StatistiquesDto s = service.statistiques();

        assertThat(s.demandesRecues()).isEqualTo(4);
        assertThat(s.offresProposees()).isEqualTo(9);
        assertThat(s.reservations()).isEqualTo(2);
        assertThat(s.missionsTerminees()).isEqualTo(1);
        assertThat(s.reservationsParStatut()).containsEntry(StatutMission.EN_ROUTE, 1L)
                .containsEntry(StatutMission.CONFIRMEE, 0L);
        assertThat(s.prixMoyen()).isEqualByComparingTo("250");
        assertThat(s.montantMissionsTerminees()).isEqualByComparingTo("300");
        assertThat(s.tauxReservation()).isEqualTo(50.0);
        assertThat(s.noteMoyenne()).isEqualTo(4.5);
        assertThat(s.nombreAvis()).isEqualTo(2);
    }

    @Test
    @DisplayName("Base vide : des 0, et rien à calculer pour les moyennes")
    void vide() {
        when(demandes.count()).thenReturn(0L);
        when(offres.count()).thenReturn(0L);
        when(reservations.findAll()).thenReturn(List.of());
        when(avis.findAll()).thenReturn(List.of());

        StatistiquesDto s = service.statistiques();

        assertThat(s.reservations()).isZero();
        assertThat(s.prixMoyen()).isNull();
        assertThat(s.tauxReservation()).isNull();
        assertThat(s.noteMoyenne()).isNull();
        assertThat(s.montantMissionsTerminees()).isEqualByComparingTo("0");
    }
}
