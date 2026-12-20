package ma.emsi.ambugo.ambulance.service;

import ma.emsi.ambugo.ambulance.dto.DemandeProcheDto;
import ma.emsi.ambugo.ambulance.event.DemandeCreeeEvent;
import ma.emsi.ambugo.ambulance.model.Ambulance;
import ma.emsi.ambugo.ambulance.model.DemandeProposee;
import ma.emsi.ambugo.ambulance.repository.AmbulanceRepository;
import ma.emsi.ambugo.ambulance.repository.DemandeProposeeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * AMB-28 : quand une demande est créée, on la transmet aux 5 ambulanciers les plus proches.
 * Règles (rapport, section 4.4.1) :
 *  - ambulance disponible, avec une position de moins de 10 minutes ;
 *  - ambulance compatible avec le type de transport demandé ;
 *  - les 5 plus proches du lieu de départ (formule de Haversine) ;
 *  - un même message reçu deux fois n'est traité qu'une fois.
 */
@Service
public class SelectionService {

    static final int NOMBRE_AMBULANCIERS = 5;
    static final int POSITION_VALABLE_MINUTES = 10;
    private static final double RAYON_TERRE_KM = 6371.0;

    private static final Logger log = LoggerFactory.getLogger(SelectionService.class);

    private final AmbulanceRepository ambulances;
    private final DemandeProposeeRepository proposees;

    public SelectionService(AmbulanceRepository ambulances, DemandeProposeeRepository proposees) {
        this.ambulances = ambulances;
        this.proposees = proposees;
    }

    /** Appelé à la réception de demande.creee. Renvoie le nombre d'ambulanciers prévenus. */
    @Transactional
    public int transmettre(DemandeCreeeEvent e) {
        if (e.demandeId() == null || e.depart() == null || e.depart().lat() == null || e.depart().lng() == null
                || e.typeTransport() == null || e.dateSouhaitee() == null) {
            log.warn("demande.creee incomplet, ignoré : {}", e);
            return 0;
        }
        if (proposees.existsByDemandeId(e.demandeId())) {
            log.info("Demande {} déjà transmise, message ignoré", e.demandeId());
            return 0;
        }

        double lat = e.depart().lat();
        double lng = e.depart().lng();
        LocalDateTime limite = LocalDateTime.now().minusMinutes(POSITION_VALABLE_MINUTES);

        List<Ambulance> plusProches = ambulances.findByDisponibleTrueAndDatePositionAfter(limite).stream()
                .filter(a -> a.getLat() != null && a.getLng() != null)
                .filter(a -> a.getType().peutTransporter(e.typeTransport()))
                .sorted(Comparator.comparingDouble(a -> distanceKm(lat, lng, a.getLat(), a.getLng())))
                .limit(NOMBRE_AMBULANCIERS)
                .toList();

        for (Ambulance a : plusProches) {
            DemandeProposee p = new DemandeProposee();
            p.setDemandeId(e.demandeId());
            p.setAmbulancierId(a.getAmbulancierId());
            p.setNomClient(e.nomClient());
            p.setDistanceKm(distanceKm(lat, lng, a.getLat(), a.getLng()));
            p.setAdresseDepart(e.depart().adresse());
            p.setAdresseDestination(e.destination() != null ? e.destination().adresse() : "");
            p.setLatDepart(lat);
            p.setLngDepart(lng);
            p.setTypeTransport(e.typeTransport());
            p.setDateSouhaitee(e.dateSouhaitee());
            proposees.save(p);
        }
        log.info("Demande {} transmise à {} ambulancier(s)", e.demandeId(), plusProches.size());
        return plusProches.size();
    }

    /**
     * Les demandes proposées à l'ambulancier connecté (on garde celles d'il y a moins d'une heure),
     * la dernière reçue en premier.
     */
    @Transactional(readOnly = true)
    public List<DemandeProcheDto> demandesProches(String ambulancierId) {
        return proposees.findByAmbulancierIdAndDateSouhaiteeAfterOrderByDateCreationDesc(
                        ambulancierId, LocalDateTime.now().minusHours(1))
                .stream().map(DemandeProcheDto::de).toList();
    }

    /** reservation.confirmee : la demande est prise, on la retire des « Demandes proches » de tous. */
    @Transactional
    public long demandeReservee(Long demandeId) {
        long retirees = proposees.deleteByDemandeId(demandeId);
        if (retirees > 0) {
            log.info("Demande {} réservée : retirée chez {} ambulancier(s)", demandeId, retirees);
        }
        return retirees;
    }

    /** Distance à vol d'oiseau entre deux points, en kilomètres (formule de Haversine). */
    static double distanceKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.pow(Math.sin(dLng / 2), 2);
        return 2 * RAYON_TERRE_KM * Math.asin(Math.sqrt(a));
    }
}
