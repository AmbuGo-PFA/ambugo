package ma.emsi.ambugo.clinique.service;

import ma.emsi.ambugo.clinique.dto.AdmissionDto;
import ma.emsi.ambugo.clinique.event.DemandeCreeeEvent;
import ma.emsi.ambugo.clinique.event.ReservationConfirmeeEvent;
import ma.emsi.ambugo.clinique.model.Admission;
import ma.emsi.ambugo.clinique.model.Clinique;
import ma.emsi.ambugo.clinique.model.Specialite;
import ma.emsi.ambugo.clinique.model.StatutAdmission;
import ma.emsi.ambugo.clinique.repository.AdmissionRepository;
import ma.emsi.ambugo.clinique.repository.CliniqueRepository;
import ma.emsi.ambugo.clinique.repository.SpecialiteRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

import static ma.emsi.ambugo.clinique.model.StatutAdmission.*;

/**
 * AMB-37 : demandes d'admission.
 * Une admission apparaît chez la clinique quand le client a réservé un ambulancier pour s'y rendre.
 * La clinique l'accepte (un lit libre en moins dans le service choisi) ou la refuse ;
 * le client voit la réponse.
 */
@Service
public class AdmissionService {

    private static final Logger log = LoggerFactory.getLogger(AdmissionService.class);

    /** Ce que la clinique voit : les admissions réservées, avec ou sans réponse. */
    private static final EnumSet<StatutAdmission> VISIBLES = EnumSet.of(EN_ATTENTE, ACCEPTEE, REFUSEE);

    private final AdmissionRepository repo;
    private final CliniqueRepository cliniques;
    private final SpecialiteRepository specialites;

    public AdmissionService(AdmissionRepository repo, CliniqueRepository cliniques,
                            SpecialiteRepository specialites) {
        this.repo = repo;
        this.cliniques = cliniques;
        this.specialites = specialites;
    }

    // ---- Messages Kafka ----

    /** demande.creee : on ne garde que les demandes vers une clinique AmbuGo. */
    @Transactional
    public void demandeRecue(DemandeCreeeEvent e) {
        Optional<Admission> existante = repo.findByDemandeId(e.demandeId());
        Clinique clinique = e.cliniqueId() == null ? null : cliniques.findById(e.cliniqueId()).orElse(null);

        if (clinique == null) {
            // destination hors AmbuGo : rien à faire (on efface une réservation reçue en avance)
            existante.filter(a -> a.getStatut() == EN_ATTENTE_DEMANDE).ifPresent(repo::delete);
            return;
        }
        if (existante.isPresent() && existante.get().getStatut() != EN_ATTENTE_DEMANDE) {
            return; // message reçu deux fois
        }
        Admission a = existante.orElseGet(Admission::new);
        a.setDemandeId(e.demandeId());
        a.setClinique(clinique);
        a.setClientId(e.clientId());
        a.setNomClient(e.nomClient());
        a.setAdresseDepart(e.depart() != null ? e.depart().adresse() : null);
        a.setTypeTransport(e.typeTransport());
        a.setDateSouhaitee(e.dateSouhaitee());
        a.setStatut(a.getReservationId() != null ? EN_ATTENTE : EN_ATTENTE_RESERVATION);
        repo.save(a);
        log.info("Demande {} vers la clinique {} enregistrée ({})", e.demandeId(), clinique.getId(), a.getStatut());
    }

    /** reservation.confirmee : la clinique reçoit la demande d'admission. */
    @Transactional
    public void reservationRecue(ReservationConfirmeeEvent e) {
        Optional<Admission> existante = repo.findByDemandeId(e.demandeId());
        if (existante.isEmpty()) {
            // demande.creee pas encore lu : on garde la réservation en attendant
            Admission a = new Admission();
            a.setDemandeId(e.demandeId());
            a.setReservationId(e.reservationId());
            a.setNomAmbulancier(e.nomAmbulancier());
            a.setStatut(EN_ATTENTE_DEMANDE);
            repo.save(a);
            return;
        }
        Admission a = existante.get();
        if (a.getStatut() == EN_ATTENTE_RESERVATION) {
            a.setReservationId(e.reservationId());
            a.setNomAmbulancier(e.nomAmbulancier());
            a.setStatut(EN_ATTENTE);
            log.info("Admission {} reçue par la clinique {}", a.getId(), a.getClinique().getId());
        }
    }

    // ---- Clinique ----

    @Transactional(readOnly = true)
    public List<AdmissionDto> lister(String gestionnaireId) {
        Clinique c = maClinique(gestionnaireId);
        return repo.findByCliniqueIdAndStatutInOrderByDateReceptionDesc(c.getId(), VISIBLES).stream()
                .map(AdmissionDto::de)
                .toList();
    }

    /** Accepter : le patient prend un lit libre du service choisi. */
    @Transactional
    public AdmissionDto accepter(Long id, Long specialiteId, String gestionnaireId) {
        Clinique c = maClinique(gestionnaireId);
        Admission a = enAttente(id, c);
        Specialite s = specialites.findByIdAndCliniqueId(specialiteId, c.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Spécialité introuvable"));
        if (s.getLitsLibres() <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Plus aucun lit libre en " + s.getNom() + " : choisissez un autre service ou refusez");
        }
        s.setLitsLibres(s.getLitsLibres() - 1);
        a.setSpecialite(s);
        a.setStatut(ACCEPTEE);
        a.setDateReponse(LocalDateTime.now());
        return AdmissionDto.de(a);
    }

    @Transactional
    public AdmissionDto refuser(Long id, String motif, String gestionnaireId) {
        Admission a = enAttente(id, maClinique(gestionnaireId));
        a.setMotifRefus(motif == null || motif.isBlank() ? null : motif.trim());
        a.setStatut(REFUSEE);
        a.setDateReponse(LocalDateTime.now());
        return AdmissionDto.de(a);
    }

    // ---- Client ----

    /** La réponse de la clinique pour une demande du client (404 si ce n'est pas la sienne). */
    @Transactional(readOnly = true)
    public AdmissionDto pourDemande(Long demandeId, String clientId) {
        return repo.findByDemandeId(demandeId)
                .filter(a -> clientId.equals(a.getClientId()))
                .filter(a -> VISIBLES.contains(a.getStatut()))
                .map(AdmissionDto::de)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Aucune demande d'admission pour cette demande"));
    }

    private Clinique maClinique(String gestionnaireId) {
        return cliniques.findByGestionnaireId(gestionnaireId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Aucune clinique enregistrée : créez d'abord la fiche de votre clinique"));
    }

    /** L'admission de cette clinique, qui attend encore une réponse. */
    private Admission enAttente(Long id, Clinique c) {
        Admission a = repo.findByIdAndCliniqueId(id, c.getId())
                .filter(x -> VISIBLES.contains(x.getStatut()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Admission introuvable"));
        if (a.getStatut() != EN_ATTENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Vous avez déjà répondu à cette admission");
        }
        return a;
    }
}
