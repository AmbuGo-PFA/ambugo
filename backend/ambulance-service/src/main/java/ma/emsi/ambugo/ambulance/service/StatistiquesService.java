package ma.emsi.ambugo.ambulance.service;

import ma.emsi.ambugo.ambulance.dto.StatistiquesAmbulancesDto;
import ma.emsi.ambugo.ambulance.model.Ambulance;
import ma.emsi.ambugo.ambulance.model.TypeTransport;
import ma.emsi.ambugo.ambulance.repository.AmbulanceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** AMB-44 : chiffres sur les ambulances pour l'admin. */
@Service
public class StatistiquesService {

    private final AmbulanceRepository ambulances;

    public StatistiquesService(AmbulanceRepository ambulances) {
        this.ambulances = ambulances;
    }

    @Transactional(readOnly = true)
    public StatistiquesAmbulancesDto statistiques() {
        List<Ambulance> toutes = ambulances.findAll();
        LocalDateTime limite = LocalDateTime.now().minusMinutes(SelectionService.POSITION_VALABLE_MINUTES);

        // tous les types apparaissent, même à 0, pour que l'écran garde toujours les mêmes colonnes
        Map<TypeTransport, Long> parType = new EnumMap<>(TypeTransport.class);
        for (TypeTransport t : TypeTransport.values()) {
            parType.put(t, 0L);
        }
        long disponibles = 0;
        long enLigne = 0;
        for (Ambulance a : toutes) {
            parType.merge(a.getType(), 1L, Long::sum);
            if (a.isDisponible()) {
                disponibles++;
                if (a.getDatePosition() != null && a.getDatePosition().isAfter(limite)) {
                    enLigne++;
                }
            }
        }
        return new StatistiquesAmbulancesDto(toutes.size(), disponibles, enLigne, parType);
    }
}
