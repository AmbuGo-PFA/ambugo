package ma.emsi.ambugo.reservation.dto;

import ma.emsi.ambugo.reservation.model.Demande;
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
        String nomClient,
        String ambulancierId,
        String nomAmbulancier,
        BigDecimal prix,
        String adresseDepart,
        String adresseDestination,
        String typeTransport,
        LocalDateTime dateSouhaitee,
        StatutMission statut,
        LocalDateTime dateCreation,
        List<Etape> etapes,
        Integer noteDonnee
) {
    public record Etape(StatutMission statut, LocalDateTime date) {}

    /** noteDonnee : la note laissée par le client (AMB-35), null s'il n'a pas encore noté. */
    public static ReservationDto de(Reservation r, String nomAmbulancier, List<HistoriqueStatut> historique,
                                    Integer noteDonnee) {
        return de(r, null, nomAmbulancier, historique, noteDonnee);
    }

    /** demande : la copie locale (nom du client, trajet), null si elle n'est pas encore arrivée. */
    public static ReservationDto de(Reservation r, Demande demande, String nomAmbulancier,
                                    List<HistoriqueStatut> historique, Integer noteDonnee) {
        return new ReservationDto(r.getId(), r.getDemandeId(), r.getOffreId(), r.getClientId(),
                demande != null ? demande.getNomClient() : null, r.getAmbulancierId(),
                nomAmbulancier, r.getPrix(),
                demande != null ? demande.getAdresseDepart() : null,
                demande != null ? demande.getAdresseDestination() : null,
                demande != null ? demande.getTypeTransport() : null,
                demande != null ? demande.getDateSouhaitee() : null,
                r.getStatut(), r.getDateCreation(),
                historique.stream().map(h -> new Etape(h.getStatut(), h.getDate())).toList(), noteDonnee);
    }
}
