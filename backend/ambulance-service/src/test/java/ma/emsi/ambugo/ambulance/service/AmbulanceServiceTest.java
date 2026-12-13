package ma.emsi.ambugo.ambulance.service;

import ma.emsi.ambugo.ambulance.dto.AmbulanceDto;
import ma.emsi.ambugo.ambulance.dto.EnregistrementAmbulanceRequest;
import ma.emsi.ambugo.ambulance.dto.PositionRequest;
import ma.emsi.ambugo.ambulance.model.Ambulance;
import ma.emsi.ambugo.ambulance.model.TypeTransport;
import ma.emsi.ambugo.ambulance.repository.AmbulanceRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AmbulanceServiceTest {

    private static final String AMBULANCIER = "kc-ambulancier-1";

    @Mock
    private AmbulanceRepository repo;

    @InjectMocks
    private AmbulanceService service;

    private static HttpStatusCode statutDe(Throwable e) {
        return ((ResponseStatusException) e).getStatusCode();
    }

    @Test
    @DisplayName("Enregistrement : ambulancier pris dans le token, immatriculation normalisée, indisponible au départ")
    void enregistrement() {
        when(repo.saveAndFlush(any(Ambulance.class))).thenAnswer(inv -> {
            Ambulance a = inv.getArgument(0);
            a.setId(1L);
            return a;
        });

        AmbulanceDto dto = service.enregistrer(
                new EnregistrementAmbulanceRequest(" 12345 - a -6 ", TypeTransport.MEDICALISE), AMBULANCIER);

        ArgumentCaptor<Ambulance> captee = ArgumentCaptor.forClass(Ambulance.class);
        verify(repo).saveAndFlush(captee.capture());
        assertThat(captee.getValue().getAmbulancierId()).isEqualTo(AMBULANCIER);
        assertThat(dto.immatriculation()).isEqualTo("12345-A-6");
        assertThat(dto.type()).isEqualTo(TypeTransport.MEDICALISE);
        assertThat(dto.disponible()).isFalse();
        assertThat(dto.lat()).isNull();
    }

    @Test
    @DisplayName("Enregistrement : refusé (409) si l'ambulancier a déjà une ambulance")
    void dejaUneAmbulance() {
        when(repo.existsByAmbulancierId(AMBULANCIER)).thenReturn(true);

        assertThatThrownBy(() -> service.enregistrer(
                new EnregistrementAmbulanceRequest("12345-A-6", TypeTransport.ASSIS), AMBULANCIER))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.CONFLICT))
                .hasMessageContaining("déjà enregistré une ambulance");
        verify(repo, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Enregistrement : refusé (409) si l'immatriculation existe déjà")
    void immatriculationPrise() {
        when(repo.existsByImmatriculation("12345-A-6")).thenReturn(true);

        assertThatThrownBy(() -> service.enregistrer(
                new EnregistrementAmbulanceRequest("12345-a-6", TypeTransport.ASSIS), AMBULANCIER))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.CONFLICT))
                .hasMessageContaining("immatriculation");
    }

    @Test
    @DisplayName("Enregistrement : deux envois simultanés → la base refuse le second, 409")
    void contrainteUnique() {
        when(repo.saveAndFlush(any(Ambulance.class))).thenThrow(new DataIntegrityViolationException("unique"));

        assertThatThrownBy(() -> service.enregistrer(
                new EnregistrementAmbulanceRequest("12345-A-6", TypeTransport.ASSIS), AMBULANCIER))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    @DisplayName("Mon ambulance : 404 si aucune n'est enregistrée")
    void aucuneAmbulance() {
        when(repo.findByAmbulancierId(AMBULANCIER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.monAmbulance(AMBULANCIER))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    @DisplayName("Mon ambulance : renvoie celle de l'ambulancier connecté")
    void monAmbulance() {
        Ambulance a = new Ambulance();
        a.setId(4L);
        a.setAmbulancierId(AMBULANCIER);
        a.setImmatriculation("12345-A-6");
        a.setType(TypeTransport.ALLONGE);
        when(repo.findByAmbulancierId(AMBULANCIER)).thenReturn(Optional.of(a));

        assertThat(service.monAmbulance(AMBULANCIER).id()).isEqualTo(4L);
    }

    private Ambulance ambulanceExistante() {
        Ambulance a = new Ambulance();
        a.setId(4L);
        a.setAmbulancierId(AMBULANCIER);
        a.setImmatriculation("12345-A-6");
        a.setType(TypeTransport.MEDICALISE);
        when(repo.findByAmbulancierId(AMBULANCIER)).thenReturn(Optional.of(a));
        return a;
    }

    @Test
    @DisplayName("Disponibilité : l'ambulancier passe disponible puis indisponible")
    void disponibilite() {
        Ambulance a = ambulanceExistante();

        assertThat(service.changerDisponibilite(true, AMBULANCIER).disponible()).isTrue();
        assertThat(a.isDisponible()).isTrue();

        assertThat(service.changerDisponibilite(false, AMBULANCIER).disponible()).isFalse();
    }

    @Test
    @DisplayName("Disponibilité : 404 si l'ambulancier n'a pas encore d'ambulance")
    void disponibiliteSansAmbulance() {
        when(repo.findByAmbulancierId(AMBULANCIER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.changerDisponibilite(true, AMBULANCIER))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    @DisplayName("Position : enregistrée avec l'heure d'envoi")
    void position() {
        Ambulance a = ambulanceExistante();

        AmbulanceDto dto = service.mettreAJourPosition(new PositionRequest(33.5731, -7.5898), AMBULANCIER);

        assertThat(dto.lat()).isEqualTo(33.5731);
        assertThat(dto.lng()).isEqualTo(-7.5898);
        assertThat(a.getDatePosition()).isNotNull();
    }
}
