package ma.emsi.ambugo.reservation.dto;

import ma.emsi.ambugo.reservation.model.Offre;
import ma.emsi.ambugo.reservation.model.StatutOffre;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OffreDto(
        Long id,
        Long demandeId,
        String nomAmbulancier,
        BigDecimal prix,
        String message,
        Double distanceKm,
        StatutOffre statut,
        LocalDateTime dateExpiration,
        LocalDateTime dateCreation
) {
    /** Une offre PROPOSEE dont le délai est passé est affichée EXPIREE. */
    public static OffreDto de(Offre o) {
        StatutOffre statut = o.getStatut() == StatutOffre.PROPOSEE && !o.estValable()
                ? StatutOffre.EXPIREE : o.getStatut();
        return new OffreDto(o.getId(), o.getDemandeId(), o.getNomAmbulancier(), o.getPrix(), o.getMessage(),
                o.getDistanceKm(), statut, o.getDateExpiration(), o.getDateCreation());
    }
}
