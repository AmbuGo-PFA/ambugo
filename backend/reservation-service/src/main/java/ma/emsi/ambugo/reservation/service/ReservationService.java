package ma.emsi.ambugo.reservation.service;

import ma.emsi.ambugo.reservation.dto.ReservationDto;
import ma.emsi.ambugo.reservation.event.MissionTermineeEvent;
import ma.emsi.ambugo.reservation.event.ReservationConfirmeeEvent;
import ma.emsi.ambugo.reservation.model.*;
import ma.emsi.ambugo.reservation.repository.AvisRepository;
import ma.emsi.ambugo.reservation.repository.DemandeRepository;
import ma.emsi.ambugo.reservation.repository.HistoriqueStatutRepository;
import ma.emsi.ambugo.reservation.repository.OffreRepository;
import ma.emsi.ambugo.reservation.repository.ReservationRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

/**
 * AMB-31 : le client choisit une offre, la réservation est créée.
 * Règles (rapport, section 4.4.4) :
 *  - seul le client propriétaire de la demande peut réserver ;
 *  - l'offre doit être encore valable (proposée, moins de 3 minutes) ;
 *  - une seule réservation par demande : deux clics simultanés -> le second reçoit 409 ;
 *  - l'offre choisie passe ACCEPTEE, les autres REFUSEE ;
 *  - reservation.confirmee est publié sur Kafka après l'enregistrement.
 */
@Service
public class ReservationService {

    private final ReservationRepository reservations;
    private final OffreRepository offres;
    private final DemandeRepository demandes;
    private final HistoriqueStatutRepository historique;
    private final ApplicationEventPublisher evenements;
    private final AvisRepository avis;

    public ReservationService(ReservationRepository reservations, OffreRepository offres, DemandeRepository demandes,
                              HistoriqueStatutRepository historique, ApplicationEventPublisher evenements,
                              AvisRepository avis) {
        this.reservations = reservations;
        this.offres = offres;
        this.demandes = demandes;
        this.historique = historique;
        this.evenements = evenements;
        this.avis = avis;
    }

    @Transactional
    public ReservationDto reserver(Long offreId, String clientId) {
        Offre offre = offres.findById(offreId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Offre introuvable"));
        Demande demande = demandes.findById(offre.getDemandeId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Demande introuvable"));
        if (!demande.getClientId().equals(clientId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette demande ne vous appartient pas");
        }
        if (reservations.existsByDemandeId(demande.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette demande est déjà réservée");
        }
        if (!offre.estValable()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cette offre n'est plus valable, choisissez-en une autre");
        }

        Reservation r = new Reservation();
        r.setDemandeId(demande.getId());
        r.setOffreId(offre.getId());
        r.setClientId(clientId);
        r.setAmbulancierId(offre.getAmbulancierId());
        r.setPrix(offre.getPrix());
        r.setStatut(StatutMission.CONFIRMEE);
        try {
            // flush tout de suite : si une autre réservation de la même demande vient d'être créée,
            // la contrainte UNIQUE(demande_id) refuse celle-ci ici, et pas plus tard
            r = reservations.saveAndFlush(r);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette demande est déjà réservée");
        }

        for (Offre o : offres.findByDemandeId(demande.getId())) {
            if (o.getId().equals(offre.getId())) {
                o.setStatut(StatutOffre.ACCEPTEE);
            } else if (o.getStatut() == StatutOffre.PROPOSEE) {
                o.setStatut(StatutOffre.REFUSEE);
            }
        }
        List<HistoriqueStatut> etapes = List.of(historique.save(new HistoriqueStatut(r.getId(), StatutMission.CONFIRMEE)));

        // publié sur Kafka après le commit (voir PublicateurEvenements)
        evenements.publishEvent(new ReservationConfirmeeEvent(
                r.getId(), r.getDemandeId(), r.getOffreId(), r.getAmbulancierId(), r.getPrix(),
                offre.getNomAmbulancier(), demande.getNomClient()));

        return ReservationDto.de(r, demande, offre.getNomAmbulancier(), etapes, null);
    }

    /**
     * AMB-36 : l'ambulancier fait avancer sa mission d'une étape :
     * CONFIRMEE -> EN_ROUTE -> PRIS_EN_CHARGE -> ARRIVE -> TERMINEE.
     * Pas de saut d'étape ni de retour en arrière. À TERMINEE, mission.terminee est publié.
     * Si deux changements arrivent en même temps (deux onglets), @Version refuse le second (409).
     */
    @Transactional
    public ReservationDto avancer(Long id, StatutMission demande, String ambulancierId) {
        Reservation r = reservations.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Réservation introuvable"));
        if (!r.getAmbulancierId().equals(ambulancierId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette mission n'est pas la vôtre");
        }
        StatutMission attendu = r.getStatut().suivant();
        if (attendu == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette mission est déjà finie");
        }
        if (demande != attendu) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Étape suivante attendue : " + attendu);
        }

        r.setStatut(attendu);
        r = reservations.saveAndFlush(r);   // le verrou optimiste vérifie la version ici
        historique.save(new HistoriqueStatut(r.getId(), attendu));

        if (attendu == StatutMission.TERMINEE) {
            evenements.publishEvent(new MissionTermineeEvent(
                    r.getId(), r.getDemandeId(), r.getAmbulancierId(), LocalDateTime.now()));
        }
        return dto(r);
    }

    @Transactional(readOnly = true)
    public List<ReservationDto> mesReservations(String clientId) {
        return reservations.findByClientIdOrderByDateCreationDesc(clientId).stream().map(this::dto).toList();
    }

    @Transactional(readOnly = true)
    public List<ReservationDto> missions(String ambulancierId) {
        return reservations.findByAmbulancierIdOrderByDateCreationDesc(ambulancierId).stream().map(this::dto).toList();
    }

    /** Administrateur : les 20 dernières réservations, la plus récente d'abord. */
    @Transactional(readOnly = true)
    public List<ReservationDto> recentes() {
        return reservations.findTop20ByOrderByDateCreationDesc().stream().map(this::dto).toList();
    }

    /** Une réservation, visible seulement par son client et son ambulancier. */
    @Transactional(readOnly = true)
    public ReservationDto consulter(Long id, String utilisateurId) {
        Reservation r = reservations.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Réservation introuvable"));
        if (!r.getClientId().equals(utilisateurId) && !r.getAmbulancierId().equals(utilisateurId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette réservation ne vous concerne pas");
        }
        return dto(r);
    }

    private ReservationDto dto(Reservation r) {
        String nom = offres.findById(r.getOffreId()).map(Offre::getNomAmbulancier).orElse(null);
        Integer note = avis.findByReservationId(r.getId()).map(a -> a.getNote()).orElse(null);
        Demande demande = demandes.findById(r.getDemandeId()).orElse(null);
        return ReservationDto.de(r, demande, nom, historique.findByReservationIdOrderByDateAsc(r.getId()), note);
    }
}
