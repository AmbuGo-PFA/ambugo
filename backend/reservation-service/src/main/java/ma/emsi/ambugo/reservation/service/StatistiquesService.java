package ma.emsi.ambugo.reservation.service;

import ma.emsi.ambugo.reservation.dto.StatistiquesDto;
import ma.emsi.ambugo.reservation.model.Avis;
import ma.emsi.ambugo.reservation.model.Reservation;
import ma.emsi.ambugo.reservation.model.StatutMission;
import ma.emsi.ambugo.reservation.repository.AvisRepository;
import ma.emsi.ambugo.reservation.repository.DemandeRepository;
import ma.emsi.ambugo.reservation.repository.OffreRepository;
import ma.emsi.ambugo.reservation.repository.ReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** AMB-44 : chiffres sur les demandes, offres, réservations et avis pour l'admin. */
@Service
public class StatistiquesService {

    private final DemandeRepository demandes;
    private final OffreRepository offres;
    private final ReservationRepository reservations;
    private final AvisRepository avis;

    public StatistiquesService(DemandeRepository demandes, OffreRepository offres,
                               ReservationRepository reservations, AvisRepository avis) {
        this.demandes = demandes;
        this.offres = offres;
        this.reservations = reservations;
        this.avis = avis;
    }

    @Transactional(readOnly = true)
    public StatistiquesDto statistiques() {
        long nbDemandes = demandes.count();
        List<Reservation> toutes = reservations.findAll();

        // tous les statuts apparaissent, même à 0
        Map<StatutMission, Long> parStatut = new EnumMap<>(StatutMission.class);
        for (StatutMission s : StatutMission.values()) {
            parStatut.put(s, 0L);
        }
        BigDecimal totalPrix = BigDecimal.ZERO;
        BigDecimal montantTerminees = BigDecimal.ZERO;
        for (Reservation r : toutes) {
            parStatut.merge(r.getStatut(), 1L, Long::sum);
            totalPrix = totalPrix.add(r.getPrix());
            if (r.getStatut() == StatutMission.TERMINEE) {
                montantTerminees = montantTerminees.add(r.getPrix());
            }
        }

        BigDecimal prixMoyen = toutes.isEmpty() ? null
                : totalPrix.divide(BigDecimal.valueOf(toutes.size()), 2, RoundingMode.HALF_UP);
        Double taux = nbDemandes == 0 ? null : arrondi(100.0 * toutes.size() / nbDemandes);

        List<Avis> lesAvis = avis.findAll();
        Double noteMoyenne = lesAvis.isEmpty() ? null
                : arrondi(lesAvis.stream().mapToInt(Avis::getNote).average().orElse(0));

        return new StatistiquesDto(nbDemandes, offres.count(), toutes.size(), parStatut,
                parStatut.get(StatutMission.TERMINEE), prixMoyen, montantTerminees, taux,
                noteMoyenne, lesAvis.size());
    }

    /** Un chiffre après la virgule. */
    private static double arrondi(double valeur) {
        return Math.round(valeur * 10) / 10.0;
    }
}
