package ma.emsi.ambugo.reservation.dto;

import ma.emsi.ambugo.reservation.model.HistoriqueStatut;
import ma.emsi.ambugo.reservation.model.Reservation;
import ma.emsi.ambugo.reservation.model.StatutMission;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ReservationDto(
        Long id,
        Long demandeId,
        Long offreId,
        String clientId,
        String ambulancierId,
        String nomAmbulancier,
        BigDecimal prix,
        StatutMission statut,
        LocalDateTime dateCreation,
        List<Etape> etapes,
        Integer noteDonnee
) {
    public record Etape(StatutMission statut, LocalDateTime date) {}

    /** noteDonnee : la note laissée par le client (AMB-35), null s'il n'a pas encore noté. */
    public static ReservationDto de(Reservation r, String nomAmbulancier, List<HistoriqueStatut> historique,
                                    Integer noteDonnee) {
        return new ReservationDto(r.getId(), r.getDemandeId(), r.getOffreId(), r.getClientId(), r.getAmbulancierId(),
                nomAmbulancier, r.getPrix(), r.getStatut(), r.getDateCreation(),
                historique.stream().map(h -> new Etape(h.getStatut(), h.getDate())).toList(), noteDonnee);
    }
}
