package ma.emsi.ambugo.ambulance.dto;

import ma.emsi.ambugo.ambulance.model.TypeTransport;

import java.util.Map;

/**
 * Chiffres pour l'écran de supervision admin (AMB-44).
 * enLigne = disponibles ET position envoyée il y a moins de 10 minutes (celles qui reçoivent les demandes).
 */
public record StatistiquesAmbulancesDto(
        long total,
        long disponibles,
        long enLigne,
        Map<TypeTransport, Long> parType
) {}
