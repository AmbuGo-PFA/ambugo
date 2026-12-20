package ma.emsi.ambugo.reservation.service;

import feign.FeignException;
import ma.emsi.ambugo.reservation.client.AmbulanceClient;
import ma.emsi.ambugo.reservation.client.DemandeProche;
import ma.emsi.ambugo.reservation.dto.OffreClientDto;
import ma.emsi.ambugo.reservation.dto.OffreDto;
import ma.emsi.ambugo.reservation.dto.PropositionOffreRequest;
import ma.emsi.ambugo.reservation.model.Demande;
import ma.emsi.ambugo.reservation.model.Offre;
import ma.emsi.ambugo.reservation.model.StatutOffre;
import ma.emsi.ambugo.reservation.repository.DemandeRepository;
import ma.emsi.ambugo.reservation.repository.OffreRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AMB-30 : l'ambulancier propose librement son prix pour une demande.
 * Règles (rapport, section 4.4.3) :
 *  - seulement pour une demande qui lui a été transmise (ambulance-service, AMB-28) ;
 *  - une seule offre par ambulancier et par demande ;
 *  - pas d'offre sur une demande déjà réservée ;
 *  - l'offre est valable 3 minutes.
 */
@Service
public class OffreService {

    private final OffreRepository offres;
    private final AmbulanceClient ambulances;
    private final DemandeRepository demandes;

    public OffreService(OffreRepository offres, AmbulanceClient ambulances, DemandeRepository demandes) {
        this.offres = offres;
        this.ambulances = ambulances;
        this.demandes = demandes;
    }

    @Transactional
    public OffreDto proposer(PropositionOffreRequest req, String ambulancierId, String nomAmbulancier) {
        DemandeProche demande = demandeProposee(req.demandeId());

        if (offres.existsByDemandeIdAndStatut(req.demandeId(), StatutOffre.ACCEPTEE)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette demande est déjà réservée");
        }
        if (offres.existsByDemandeIdAndAmbulancierId(req.demandeId(), ambulancierId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Vous avez déjà proposé un prix pour cette demande");
        }

        Offre o = new Offre();
        o.setDemandeId(req.demandeId());
        o.setAmbulancierId(ambulancierId);
        o.setNomAmbulancier(nomAmbulancier);
        o.setPrix(req.prix());
        o.setMessage(req.message() == null || req.message().isBlank() ? null : req.message().trim());
        o.setDistanceKm(demande.distanceKm());
        o.setStatut(StatutOffre.PROPOSEE);
        try {
            return OffreDto.de(offres.saveAndFlush(o));
        } catch (DataIntegrityViolationException e) {
            // deux clics en même temps : la contrainte UNIQUE (demande, ambulancier) tranche
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Vous avez déjà proposé un prix pour cette demande");
        }
    }

    /** Les offres envoyées par l'ambulancier connecté, les plus récentes d'abord. */
    @Transactional(readOnly = true)
    public List<OffreDto> mesOffres(String ambulancierId) {
        return offres.findByAmbulancierIdOrderByDateCreationDesc(ambulancierId).stream()
                .map(o -> OffreDto.de(o, demandes.findById(o.getDemandeId()).orElse(null)))
                .toList();
    }

    /**
     * AMB-29 : les offres encore valables pour une demande du client connecté, triées.
     * tri = "prix" (le moins cher d'abord, par défaut), "note" (la meilleure d'abord)
     * ou "distance" (le plus proche d'abord).
     */
    @Transactional(readOnly = true)
    public List<OffreClientDto> offresPourClient(Long demandeId, String clientId, String tri) {
        Demande demande = demandes.findById(demandeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Demande introuvable"));
        if (!demande.getClientId().equals(clientId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette demande ne vous appartient pas");
        }

        List<Offre> valables = offres.findByDemandeId(demandeId).stream().filter(Offre::estValable).toList();
        if (valables.isEmpty()) {
            return List.of();
        }

        Map<String, Object[]> notes = new HashMap<>();
        for (Object[] ligne : offres.notesDesAmbulanciers(valables.stream().map(Offre::getAmbulancierId).toList())) {
            notes.put((String) ligne[0], ligne);
        }

        return valables.stream()
                .map(o -> {
                    Object[] n = notes.get(o.getAmbulancierId());
                    Double moyenne = n == null ? null : Math.round(((Number) n[1]).doubleValue() * 10) / 10.0;
                    long nombre = n == null ? 0 : ((Number) n[2]).longValue();
                    return OffreClientDto.de(o, moyenne, nombre);
                })
                .sorted(comparateur(tri))
                .toList();
    }

    static Comparator<OffreClientDto> comparateur(String tri) {
        if ("note".equalsIgnoreCase(tri)) {
            // sans avis = tout en bas
            return Comparator.comparing(OffreClientDto::noteMoyenne, Comparator.nullsLast(Comparator.reverseOrder()));
        }
        if ("distance".equalsIgnoreCase(tri)) {
            return Comparator.comparing(OffreClientDto::distanceKm, Comparator.nullsLast(Comparator.naturalOrder()));
        }
        return Comparator.comparing(OffreClientDto::prix);
    }

    /** Vérifie auprès d'ambulance-service que la demande a bien été transmise à cet ambulancier. */
    private DemandeProche demandeProposee(Long demandeId) {
        List<DemandeProche> proches;
        try {
            proches = ambulances.demandesProches();
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Service des ambulances indisponible, réessayez dans un instant");
        }
        return proches.stream()
                .filter(d -> d.demandeId().equals(demandeId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Cette demande ne vous a pas été proposée"));
    }
}
