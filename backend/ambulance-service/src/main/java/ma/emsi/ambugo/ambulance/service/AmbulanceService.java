package ma.emsi.ambugo.ambulance.service;

import ma.emsi.ambugo.ambulance.dto.AmbulanceDto;
import ma.emsi.ambugo.ambulance.dto.EnregistrementAmbulanceRequest;
import ma.emsi.ambugo.ambulance.dto.PositionRequest;
import ma.emsi.ambugo.ambulance.model.Ambulance;
import ma.emsi.ambugo.ambulance.repository.AmbulanceRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Locale;

@Service
public class AmbulanceService {

    private final AmbulanceRepository repo;

    public AmbulanceService(AmbulanceRepository repo) {
        this.repo = repo;
    }

    /**
     * L'ambulancier connecté enregistre son ambulance (une seule par ambulancier).
     * Elle commence "indisponible" et sans position : il se déclare disponible ensuite.
     */
    @Transactional
    public AmbulanceDto enregistrer(EnregistrementAmbulanceRequest req, String ambulancierId) {
        if (repo.existsByAmbulancierId(ambulancierId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Vous avez déjà enregistré une ambulance");
        }
        String immatriculation = normaliser(req.immatriculation());
        if (repo.existsByImmatriculation(immatriculation)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette immatriculation est déjà enregistrée");
        }

        Ambulance a = new Ambulance();
        a.setAmbulancierId(ambulancierId);
        a.setImmatriculation(immatriculation);
        a.setType(req.type());
        a.setDisponible(false);
        try {
            return AmbulanceDto.de(repo.saveAndFlush(a));
        } catch (DataIntegrityViolationException e) {
            // deux enregistrements au même moment : la contrainte UNIQUE de la base tranche
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette ambulance est déjà enregistrée");
        }
    }

    /** L'ambulance de l'ambulancier connecté ; 404 s'il n'en a pas encore (l'écran propose alors de l'enregistrer). */
    @Transactional(readOnly = true)
    public AmbulanceDto monAmbulance(String ambulancierId) {
        return AmbulanceDto.de(trouver(ambulancierId));
    }

    /**
     * L'ambulancier se déclare disponible (true) ou indisponible (false).
     * Indisponible : il ne reçoit plus de nouvelles demandes, sa dernière position est gardée.
     */
    @Transactional
    public AmbulanceDto changerDisponibilite(boolean disponible, String ambulancierId) {
        Ambulance a = trouver(ambulancierId);
        a.setDisponible(disponible);
        return AmbulanceDto.de(a);
    }

    /**
     * Enregistre la position actuelle de l'ambulance, avec l'heure.
     * Une position trop ancienne (plus de 10 minutes) ne sera pas prise en compte
     * pour trouver les ambulanciers proches (AMB-28).
     */
    @Transactional
    public AmbulanceDto mettreAJourPosition(PositionRequest req, String ambulancierId) {
        Ambulance a = trouver(ambulancierId);
        a.setLat(req.lat());
        a.setLng(req.lng());
        a.setDatePosition(LocalDateTime.now());
        return AmbulanceDto.de(a);
    }

    Ambulance trouver(String ambulancierId) {
        return repo.findByAmbulancierId(ambulancierId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Aucune ambulance enregistrée"));
    }

    /** " 12345 - a -6 " devient "12345-A-6" : deux saisies différentes de la même plaque sont reconnues. */
    static String normaliser(String immatriculation) {
        // « 12345 | a / 6 » ou « 12345 a 6 » -> « 12345-A-6 »
        return immatriculation.trim()
                .replaceAll("\\s*[-|/]\\s*|\\s+", "-")
                .toUpperCase(Locale.ROOT);
    }
}
