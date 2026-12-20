package ma.emsi.ambugo.reservation.dto;

import ma.emsi.ambugo.reservation.model.Demande;
import ma.emsi.ambugo.reservation.model.Offre;
import ma.emsi.ambugo.reservation.model.StatutOffre;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;

public record OffreDto(
        Long id,
        Long demandeId,
        String nomAmbulancier,
        String nomClient,
        String adresseDepart,
        String adresseDestination,
        BigDecimal prix,
        String message,
        Double distanceKm,
        StatutOffre statut,
        LocalDateTime dateExpiration,
        LocalDateTime dateCreation,
        // temps restant calculé par le serveur (le navigateur n'est pas forcément à la même heure)
        long secondesRestantes
) {
    /** Une offre PROPOSEE dont le délai est passé est affichée EXPIREE. */
    public static OffreDto de(Offre o) {
        return de(o, null);
    }

    /** Avec le nom du client et le trajet de la demande (copie locale), pour « Mes offres ». */
    public static OffreDto de(Offre o, Demande d) {
        StatutOffre statut = o.getStatut() == StatutOffre.PROPOSEE && !o.estValable()
                ? StatutOffre.EXPIREE : o.getStatut();
        return new OffreDto(o.getId(), o.getDemandeId(), o.getNomAmbulancier(),
                d != null ? d.getNomClient() : null,
                d != null ? d.getAdresseDepart() : null,
                d != null ? d.getAdresseDestination() : null,
                o.getPrix(), o.getMessage(),
                o.getDistanceKm(), statut, o.getDateExpiration(), o.getDateCreation(),
                statut == StatutOffre.PROPOSEE && o.getDateExpiration() != null
                        ? Math.max(0, Duration.between(LocalDateTime.now(), o.getDateExpiration()).getSeconds()) : 0);
    }
}
