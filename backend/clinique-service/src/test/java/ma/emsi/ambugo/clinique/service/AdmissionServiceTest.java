package ma.emsi.ambugo.clinique.service;

import ma.emsi.ambugo.clinique.dto.AdmissionDto;
import ma.emsi.ambugo.clinique.event.DemandeCreeeEvent;
import ma.emsi.ambugo.clinique.event.ReservationConfirmeeEvent;
import ma.emsi.ambugo.clinique.model.Admission;
import ma.emsi.ambugo.clinique.model.Clinique;
import ma.emsi.ambugo.clinique.model.Specialite;
import ma.emsi.ambugo.clinique.model.StatutAdmission;
import ma.emsi.ambugo.clinique.repository.AdmissionRepository;
import ma.emsi.ambugo.clinique.repository.CliniqueRepository;
import ma.emsi.ambugo.clinique.repository.SpecialiteRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdmissionServiceTest {

    private static final String GESTIONNAIRE = "kc-gestionnaire-1";
    private static final String CLIENT = "kc-client-1";

    @Mock
    private AdmissionRepository repo;

    @Mock
    private CliniqueRepository cliniques;

    @Mock
    private SpecialiteRepository specialites;

    @InjectMocks
    private AdmissionService service;

    private static HttpStatusCode statutDe(Throwable e) {
        return ((ResponseStatusException) e).getStatusCode();
    }

    private static Clinique clinique() {
        Clinique c = new Clinique();
        c.setId(1L);
        c.setNom("Clinique B");
        return c;
    }

    private static DemandeCreeeEvent demande(Long cliniqueId) {
        return new DemandeCreeeEvent(10L, CLIENT, "Fatima Zahra", new DemandeCreeeEvent.Lieu("Rue 1, Casablanca", 33.5, -7.6),
                cliniqueId, LocalDateTime.of(2026, 12, 14, 10, 0), "ALLONGE");
    }

    private static Admission admission(StatutAdmission statut) {
        Admission a = new Admission();
        a.setId(5L);
        a.setDemandeId(10L);
        a.setClinique(clinique());
        a.setClientId(CLIENT);
        a.setStatut(statut);
        return a;
    }

    private static Specialite cardiologie(int litsLibres) {
        Specialite s = new Specialite();
        s.setId(3L);
        s.setNom("Cardiologie");
        s.setLitsTotal(10);
        s.setLitsLibres(litsLibres);
        return s;
    }

    @Test
    @DisplayName("demande.creee vers une clinique AmbuGo : gardée, invisible tant qu'il n'y a pas de réservation")
    void demandeVersClinique() {
        when(repo.findByDemandeId(10L)).thenReturn(Optional.empty());
        when(cliniques.findById(1L)).thenReturn(Optional.of(clinique()));

        service.demandeRecue(demande(1L));

        ArgumentCaptor<Admission> captee = ArgumentCaptor.forClass(Admission.class);
        verify(repo).save(captee.capture());
        assertThat(captee.getValue().getStatut()).isEqualTo(StatutAdmission.EN_ATTENTE_RESERVATION);
        assertThat(captee.getValue().getAdresseDepart()).isEqualTo("Rue 1, Casablanca");
        assertThat(captee.getValue().getClientId()).isEqualTo(CLIENT);
    }

    @Test
    @DisplayName("demande.creee sans clinique AmbuGo : rien n'est enregistré")
    void demandeSansClinique() {
        when(repo.findByDemandeId(10L)).thenReturn(Optional.empty());

        service.demandeRecue(demande(null));

        verify(repo, never()).save(any());
    }

    @Test
    @DisplayName("reservation.confirmee : l'admission passe EN_ATTENTE pour la clinique")
    void reservationApresDemande() {
        Admission a = admission(StatutAdmission.EN_ATTENTE_RESERVATION);
        when(repo.findByDemandeId(10L)).thenReturn(Optional.of(a));

        service.reservationRecue(new ReservationConfirmeeEvent(7L, 10L, "Youssef B."));

        assertThat(a.getStatut()).isEqualTo(StatutAdmission.EN_ATTENTE);
        assertThat(a.getReservationId()).isEqualTo(7L);
    }

    @Test
    @DisplayName("réservation reçue avant la demande : l'admission est complétée à l'arrivée de la demande")
    void reservationAvantDemande() {
        Admission enAttente = new Admission();
        enAttente.setDemandeId(10L);
        enAttente.setReservationId(7L);
        enAttente.setStatut(StatutAdmission.EN_ATTENTE_DEMANDE);
        when(repo.findByDemandeId(10L)).thenReturn(Optional.of(enAttente));
        when(cliniques.findById(1L)).thenReturn(Optional.of(clinique()));

        service.demandeRecue(demande(1L));

        assertThat(enAttente.getStatut()).isEqualTo(StatutAdmission.EN_ATTENTE);
        assertThat(enAttente.getClinique().getNom()).isEqualTo("Clinique B");
    }

    @Test
    @DisplayName("accepter : un lit libre en moins dans le service choisi")
    void accepterDiminueLesLits() {
        Specialite s = cardiologie(4);
        when(cliniques.findByGestionnaireId(GESTIONNAIRE)).thenReturn(Optional.of(clinique()));
        when(repo.findByIdAndCliniqueId(5L, 1L)).thenReturn(Optional.of(admission(StatutAdmission.EN_ATTENTE)));
        when(specialites.findByIdAndCliniqueId(3L, 1L)).thenReturn(Optional.of(s));

        AdmissionDto dto = service.accepter(5L, 3L, GESTIONNAIRE);

        assertThat(s.getLitsLibres()).isEqualTo(3);
        assertThat(dto.statut()).isEqualTo(StatutAdmission.ACCEPTEE);
        assertThat(dto.specialite()).isEqualTo("Cardiologie");
        assertThat(dto.dateReponse()).isNotNull();
    }

    @Test
    @DisplayName("accepter sans lit libre : 409")
    void accepterSansLit() {
        when(cliniques.findByGestionnaireId(GESTIONNAIRE)).thenReturn(Optional.of(clinique()));
        when(repo.findByIdAndCliniqueId(5L, 1L)).thenReturn(Optional.of(admission(StatutAdmission.EN_ATTENTE)));
        when(specialites.findByIdAndCliniqueId(3L, 1L)).thenReturn(Optional.of(cardiologie(0)));

        assertThatThrownBy(() -> service.accepter(5L, 3L, GESTIONNAIRE))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    @DisplayName("répondre deux fois : 409, les lits ne bougent pas")
    void dejaRepondu() {
        when(cliniques.findByGestionnaireId(GESTIONNAIRE)).thenReturn(Optional.of(clinique()));
        when(repo.findByIdAndCliniqueId(5L, 1L)).thenReturn(Optional.of(admission(StatutAdmission.REFUSEE)));

        assertThatThrownBy(() -> service.accepter(5L, 3L, GESTIONNAIRE))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.CONFLICT));
        verify(specialites, never()).findByIdAndCliniqueId(any(), any());
    }

    @Test
    @DisplayName("refuser : statut REFUSEE avec le motif")
    void refuser() {
        when(cliniques.findByGestionnaireId(GESTIONNAIRE)).thenReturn(Optional.of(clinique()));
        when(repo.findByIdAndCliniqueId(5L, 1L)).thenReturn(Optional.of(admission(StatutAdmission.EN_ATTENTE)));

        AdmissionDto dto = service.refuser(5L, "  Service complet  ", GESTIONNAIRE);

        assertThat(dto.statut()).isEqualTo(StatutAdmission.REFUSEE);
        assertThat(dto.motifRefus()).isEqualTo("Service complet");
    }

    @Test
    @DisplayName("le client voit la réponse de la clinique, un autre client reçoit 404")
    void clientVoitLaReponse() {
        Admission a = admission(StatutAdmission.ACCEPTEE);
        when(repo.findByDemandeId(10L)).thenReturn(Optional.of(a));

        assertThat(service.pourDemande(10L, CLIENT).nomClinique()).isEqualTo("Clinique B");
        assertThatThrownBy(() -> service.pourDemande(10L, "kc-autre-client"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.NOT_FOUND));
    }
}
