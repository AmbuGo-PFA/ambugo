package ma.emsi.ambugo.ambulance.service;

import ma.emsi.ambugo.ambulance.dto.StatistiquesAmbulancesDto;
import ma.emsi.ambugo.ambulance.model.Ambulance;
import ma.emsi.ambugo.ambulance.model.TypeTransport;
import ma.emsi.ambugo.ambulance.repository.AmbulanceRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatistiquesServiceTest {

    @Mock
    private AmbulanceRepository ambulances;

    @InjectMocks
    private StatistiquesService service;

    private static Ambulance ambulance(TypeTransport type, boolean disponible, LocalDateTime position) {
        Ambulance a = new Ambulance();
        a.setType(type);
        a.setDisponible(disponible);
        a.setDatePosition(position);
        return a;
    }

    @Test
    @DisplayName("Compte le total, les disponibles, celles en ligne et chaque type")
    void statistiques() {
        LocalDateTime maintenant = LocalDateTime.now();
        when(ambulances.findAll()).thenReturn(List.of(
                ambulance(TypeTransport.ASSIS, true, maintenant.minusMinutes(2)),      // en ligne
                ambulance(TypeTransport.ASSIS, true, maintenant.minusMinutes(30)),     // position trop vieille
                ambulance(TypeTransport.MEDICALISE, false, maintenant.minusMinutes(1)) // indisponible
        ));

        StatistiquesAmbulancesDto s = service.statistiques();

        assertThat(s.total()).isEqualTo(3);
        assertThat(s.disponibles()).isEqualTo(2);
        assertThat(s.enLigne()).isEqualTo(1);
        assertThat(s.parType()).containsEntry(TypeTransport.ASSIS, 2L)
                .containsEntry(TypeTransport.ALLONGE, 0L)
                .containsEntry(TypeTransport.MEDICALISE, 1L);
    }

    @Test
    @DisplayName("Aucune ambulance : tout est à 0")
    void vide() {
        when(ambulances.findAll()).thenReturn(List.of());

        StatistiquesAmbulancesDto s = service.statistiques();

        assertThat(s.total()).isZero();
        assertThat(s.enLigne()).isZero();
        assertThat(s.parType()).hasSize(3).allSatisfy((type, nombre) -> assertThat(nombre).isZero());
    }
}
