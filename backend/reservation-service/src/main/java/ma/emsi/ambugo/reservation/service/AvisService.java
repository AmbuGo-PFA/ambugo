package ma.emsi.ambugo.reservation.service;

import ma.emsi.ambugo.reservation.dto.AvisDto;
import ma.emsi.ambugo.reservation.dto.AvisRequest;
import ma.emsi.ambugo.reservation.dto.ResumeAvisDto;
import ma.emsi.ambugo.reservation.model.Avis;
import ma.emsi.ambugo.reservation.model.Reservation;
import ma.emsi.ambugo.reservation.model.StatutMission;
import ma.emsi.ambugo.reservation.repository.AvisRepository;
import ma.emsi.ambugo.reservation.repository.ReservationRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * AMB-35 : après la mission, le client note l'ambulancier de 1 à 5, une seule fois.
 * La note moyenne apparaît ensuite à côté des offres de cet ambulancier (AMB-29).
 */
@Service
public class AvisService {

    private final AvisRepository avis;
    private final ReservationRepository reservations;

    public AvisService(AvisRepository avis, ReservationRepository reservations) {
        this.avis = avis;
        this.reservations = reservations;
    }

    @Transactional
    public AvisDto noter(Long reservationId, AvisRequest req, String clientId) {
        Reservation r = reservations.findById(reservationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Réservation introuvable"));
        if (!r.getClientId().equals(clientId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette réservation ne vous appartient pas");
        }
        if (r.getStatut() != StatutMission.TERMINEE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Vous pourrez noter à la fin de la mission");
        }
        if (avis.existsByReservationId(reservationId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Vous avez déjà noté cette mission");
        }
        String commentaire = req.commentaire() == null || req.commentaire().isBlank() ? null : req.commentaire().trim();
        try {
            return AvisDto.de(avis.saveAndFlush(
                    new Avis(reservationId, clientId, r.getAmbulancierId(), req.note(), commentaire)));
        } catch (DataIntegrityViolationException e) {
            // deux envois en même temps : la contrainte UNIQUE(reservation_id) tranche
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Vous avez déjà noté cette mission");
        }
    }

    @Transactional(readOnly = true)
    public ResumeAvisDto resume(String ambulancierId) {
        List<Object[]> lignes = avis.resume(ambulancierId);
        if (lignes.isEmpty() || lignes.get(0)[0] == null) {
            return new ResumeAvisDto(null, 0);
        }
        Object[] ligne = lignes.get(0);
        double moyenne = ((Number) ligne[0]).doubleValue();
        return new ResumeAvisDto(Math.round(moyenne * 10) / 10.0, ((Number) ligne[1]).longValue());
    }
}
