package ma.emsi.ambugo.reservation.dto;

import ma.emsi.ambugo.reservation.model.Offre;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Une offre telle que le client la voit pour comparer (écran « Offres reçues »). */
public record OffreClientDto(
        Long id,
        String nomAmbulancier,
        BigDecimal prix,
        String message,
        Double distanceKm,
        Double noteMoyenne,
        long nombreAvis,
        LocalDateTime dateExpiration
) {
    public static OffreClientDto de(Offre o, Double noteMoyenne, long nombreAvis) {
        return new OffreClientDto(o.getId(), o.getNomAmbulancier(), o.getPrix(), o.getMessage(),
                o.getDistanceKm(), noteMoyenne, nombreAvis, o.getDateExpiration());
    }
}
