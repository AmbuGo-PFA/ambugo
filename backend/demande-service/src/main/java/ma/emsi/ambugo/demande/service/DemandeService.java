package ma.emsi.ambugo.demande.service;

import ma.emsi.ambugo.demande.dto.CreationDemandeRequest;
import ma.emsi.ambugo.demande.dto.DemandeDto;
import ma.emsi.ambugo.demande.event.DemandeCreeeEvent;
import ma.emsi.ambugo.demande.model.DemandeTransport;
import ma.emsi.ambugo.demande.model.StatutDemande;
import ma.emsi.ambugo.demande.repository.DemandeTransportRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class DemandeService {

    private static final Logger log = LoggerFactory.getLogger(DemandeService.class);

    private final DemandeTransportRepository repo;
    private final ApplicationEventPublisher evenements;

    public DemandeService(DemandeTransportRepository repo, ApplicationEventPublisher evenements) {
        this.repo = repo;
        this.evenements = evenements;
    }

    /**
     * Le client crée une demande. clientId vient du token (jamais du corps de la requête).
     * L'événement demande.creee part sur Kafka une fois la demande enregistrée (voir PublicateurEvenements).
     */
    @Transactional
    public DemandeDto creer(CreationDemandeRequest req, String clientId) {
        return creer(req, clientId, null);
    }

    /** nomClient : prénom et nom lus dans le token, recopiés dans demande.creee. */
    @Transactional
    public DemandeDto creer(CreationDemandeRequest req, String clientId, String nomClient) {
        DemandeTransport d = new DemandeTransport();
        d.setClientId(clientId);
        d.setNomClient(nomClient);
        d.setAdresseDepart(req.adresseDepart().trim());
        d.setLatDepart(req.latDepart());
        d.setLngDepart(req.lngDepart());
        d.setAdresseDestination(req.adresseDestination().trim());
        d.setLatDestination(req.latDestination());
        d.setLngDestination(req.lngDestination());
        d.setCliniqueId(req.cliniqueId());
        d.setDateSouhaitee(req.dateSouhaitee());
        d.setTypeTransport(req.typeTransport());
        d.setStatut(StatutDemande.EN_ATTENTE_OFFRES);

        DemandeTransport enregistree = repo.save(d);
        evenements.publishEvent(DemandeCreeeEvent.de(enregistree));
        return DemandeDto.de(enregistree);
    }

    /** Les demandes du client connecté, la plus récente en premier. */
    @Transactional(readOnly = true)
    public List<DemandeDto> mesDemandes(String clientId) {
        return repo.findByClientIdOrderByDateCreationDesc(clientId).stream()
                .map(DemandeDto::de)
                .toList();
    }

    /** Un client ne voit que ses propres demandes ; un ambulancier peut consulter n'importe laquelle. */
    @Transactional(readOnly = true)
    public DemandeDto consulter(Long id, String utilisateurId, boolean estAmbulancier) {
        DemandeTransport d = trouver(id);
        if (!estAmbulancier) {
            verifierProprietaire(d, utilisateurId);
        }
        return DemandeDto.de(d);
    }

    /** Annulation par le client propriétaire, seulement tant qu'aucune offre n'a été acceptée. */
    @Transactional
    public DemandeDto annuler(Long id, String clientId) {
        DemandeTransport d = trouver(id);
        verifierProprietaire(d, clientId);
        if (d.getStatut() != StatutDemande.EN_ATTENTE_OFFRES) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Seule une demande en attente d'offres peut être annulée");
        }
        d.setStatut(StatutDemande.ANNULEE);
        return DemandeDto.de(d);
    }

    /**
     * reservation.confirmee : une offre a été acceptée, la demande passe à CONFIRMEE.
     * Le client ne peut donc plus l'annuler. Un message reçu deux fois ne change rien.
     */
    @Transactional
    public void reservationConfirmee(Long demandeId) {
        DemandeTransport d = repo.findById(demandeId).orElse(null);
        if (d == null) {
            log.warn("reservation.confirmee pour la demande {} inconnue, ignoré", demandeId);
            return;
        }
        if (d.getStatut() == StatutDemande.EN_ATTENTE_OFFRES) {
            d.setStatut(StatutDemande.CONFIRMEE);
            log.info("Demande {} confirmée", demandeId);
        } else if (d.getStatut() == StatutDemande.ANNULEE) {
            // le client a annulé juste avant que l'offre soit acceptée
            log.warn("Demande {} déjà annulée mais une réservation a été confirmée", demandeId);
        }
    }

    /** mission.terminee : l'ambulancier a fini la mission, la demande passe à TERMINEE. */
    @Transactional
    public void missionTerminee(Long demandeId) {
        DemandeTransport d = repo.findById(demandeId).orElse(null);
        if (d == null) {
            log.warn("mission.terminee pour la demande {} inconnue, ignoré", demandeId);
            return;
        }
        if (d.getStatut() != StatutDemande.TERMINEE) {
            d.setStatut(StatutDemande.TERMINEE);
            log.info("Demande {} terminée", demandeId);
        }
    }

    private DemandeTransport trouver(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Demande introuvable"));
    }

    private static void verifierProprietaire(DemandeTransport d, String utilisateurId) {
        if (!d.getClientId().equals(utilisateurId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette demande ne vous appartient pas");
        }
    }
}
