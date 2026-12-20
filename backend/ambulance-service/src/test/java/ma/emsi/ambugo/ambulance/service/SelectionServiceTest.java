package ma.emsi.ambugo.ambulance.service;

import ma.emsi.ambugo.ambulance.event.DemandeCreeeEvent;
import ma.emsi.ambugo.ambulance.model.Ambulance;
import ma.emsi.ambugo.ambulance.model.DemandeProposee;
import ma.emsi.ambugo.ambulance.model.TypeTransport;
import ma.emsi.ambugo.ambulance.repository.AmbulanceRepository;
import ma.emsi.ambugo.ambulance.repository.DemandeProposeeRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SelectionServiceTest {

    // Départ : place Mohammed V, Casablanca
    private static final double LAT = 33.5928;
    private static final double LNG = -7.6192;

    @Mock
    private AmbulanceRepository ambulances;

    @Mock
    private DemandeProposeeRepository proposees;

    @InjectMocks
    private SelectionService service;

    private static Ambulance ambulance(String ambulancier, TypeTransport type, double lat, double lng) {
        Ambulance a = new Ambulance();
        a.setAmbulancierId(ambulancier);
        a.setImmatriculation("IMM-" + ambulancier);
        a.setType(type);
        a.setDisponible(true);
        a.setLat(lat);
        a.setLng(lng);
        a.setDatePosition(LocalDateTime.now());
        return a;
    }

    private static DemandeCreeeEvent demande(long id, TypeTransport type) {
        return new DemandeCreeeEvent(id, "kc-client-1", "Fatima Zahra",
                new DemandeCreeeEvent.Lieu("Place Mohammed V", LAT, LNG),
                new DemandeCreeeEvent.Lieu("Clinique Al Amal", 33.58, -7.63),
                null, LocalDateTime.now().plusHours(2), type);
    }

    private List<DemandeProposee> enregistrees() {
        ArgumentCaptor<DemandeProposee> captees = ArgumentCaptor.forClass(DemandeProposee.class);
        verify(proposees, atLeast(0)).save(captees.capture());
        return captees.getAllValues();
    }

    @Test
    @DisplayName("Haversine : Casablanca - Rabat ≈ 87 km")
    void haversine() {
        double d = SelectionService.distanceKm(33.5731, -7.5898, 34.0209, -6.8416);
        assertThat(d).isCloseTo(87.0, within(3.0));
    }

    @Test
    @DisplayName("Compatibilité : médicalisé fait tout, allongé fait allongé et assis, assis seulement assis")
    void compatibilite() {
        assertThat(TypeTransport.MEDICALISE.peutTransporter(TypeTransport.ASSIS)).isTrue();
        assertThat(TypeTransport.ALLONGE.peutTransporter(TypeTransport.ASSIS)).isTrue();
        assertThat(TypeTransport.ALLONGE.peutTransporter(TypeTransport.MEDICALISE)).isFalse();
        assertThat(TypeTransport.ASSIS.peutTransporter(TypeTransport.ALLONGE)).isFalse();
    }

    @Test
    @DisplayName("Seuls les 5 ambulanciers les plus proches reçoivent la demande")
    void cinqPlusProches() {
        List<Ambulance> liste = new ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            // l'ambulance i est à environ i km au nord du départ
            liste.add(ambulance("amb-" + i, TypeTransport.MEDICALISE, LAT + i * 0.009, LNG));
        }
        java.util.Collections.reverse(liste); // ordre de la base quelconque
        when(ambulances.findByDisponibleTrueAndDatePositionAfter(any())).thenReturn(liste);

        int prevenus = service.transmettre(demande(10L, TypeTransport.ASSIS));

        assertThat(prevenus).isEqualTo(5);
        assertThat(enregistrees())
                .extracting(DemandeProposee::getAmbulancierId)
                .containsExactly("amb-1", "amb-2", "amb-3", "amb-4", "amb-5");
    }

    @Test
    @DisplayName("Une ambulance pas assez équipée n'est pas prévenue")
    void typeIncompatible() {
        when(ambulances.findByDisponibleTrueAndDatePositionAfter(any())).thenReturn(List.of(
                ambulance("assis-proche", TypeTransport.ASSIS, LAT, LNG),
                ambulance("medicalise-loin", TypeTransport.MEDICALISE, LAT + 0.05, LNG)));

        int prevenus = service.transmettre(demande(11L, TypeTransport.MEDICALISE));

        assertThat(prevenus).isEqualTo(1);
        assertThat(enregistrees()).extracting(DemandeProposee::getAmbulancierId)
                .containsExactly("medicalise-loin");
    }

    @Test
    @DisplayName("Message reçu deux fois : la demande n'est transmise qu'une fois")
    void idempotence() {
        when(proposees.existsByDemandeId(12L)).thenReturn(true);

        assertThat(service.transmettre(demande(12L, TypeTransport.ASSIS))).isZero();
        verify(proposees, never()).save(any());
        verifyNoInteractions(ambulances);
    }

    @Test
    @DisplayName("Demande sans coordonnées de départ : ignorée")
    void sansCoordonnees() {
        DemandeCreeeEvent e = new DemandeCreeeEvent(13L, "kc-client-1", "Fatima Zahra",
                new DemandeCreeeEvent.Lieu("Adresse sans carte", null, null),
                new DemandeCreeeEvent.Lieu("Clinique", 33.58, -7.63),
                null, LocalDateTime.now(), TypeTransport.ASSIS);

        assertThat(service.transmettre(e)).isZero();
        verify(proposees, never()).save(any());
    }
}
