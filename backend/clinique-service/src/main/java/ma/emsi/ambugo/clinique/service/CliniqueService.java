package ma.emsi.ambugo.clinique.service;

import ma.emsi.ambugo.clinique.dto.CliniqueDto;
import ma.emsi.ambugo.clinique.dto.FicheCliniqueRequest;
import ma.emsi.ambugo.clinique.model.Clinique;
import ma.emsi.ambugo.clinique.repository.CliniqueRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CliniqueService {

    private final CliniqueRepository repo;

    public CliniqueService(CliniqueRepository repo) {
        this.repo = repo;
    }

    /** Le gestionnaire connecté crée la fiche de sa clinique (une seule par gestionnaire). */
    @Transactional
    public CliniqueDto creer(FicheCliniqueRequest req, String gestionnaireId) {
        if (repo.existsByGestionnaireId(gestionnaireId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Vous avez déjà créé la fiche de votre clinique");
        }
        Clinique c = new Clinique();
        c.setGestionnaireId(gestionnaireId);
        remplir(c, req);
        try {
            return CliniqueDto.de(repo.saveAndFlush(c));
        } catch (DataIntegrityViolationException e) {
            // deux créations au même moment : la contrainte UNIQUE de la base tranche
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Vous avez déjà créé la fiche de votre clinique");
        }
    }

    /** La clinique du gestionnaire connecté ; 404 s'il ne l'a pas encore créée (l'écran propose alors de le faire). */
    @Transactional(readOnly = true)
    public CliniqueDto maClinique(String gestionnaireId) {
        return CliniqueDto.de(trouverPourGestionnaire(gestionnaireId));
    }

    @Transactional
    public CliniqueDto modifier(FicheCliniqueRequest req, String gestionnaireId) {
        Clinique c = trouverPourGestionnaire(gestionnaireId);
        remplir(c, req);
        return CliniqueDto.de(c);
    }

    /** Toutes les cliniques, par ordre alphabétique : le client y choisit sa destination. */
    @Transactional(readOnly = true)
    public List<CliniqueDto> lister() {
        return repo.findAllByOrderByNomAsc().stream()
                .map(CliniqueDto::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public CliniqueDto consulter(Long id) {
        return repo.findById(id)
                .map(CliniqueDto::de)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Clinique introuvable"));
    }

    private Clinique trouverPourGestionnaire(String gestionnaireId) {
        return repo.findByGestionnaireId(gestionnaireId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Aucune clinique enregistrée"));
    }

    private static void remplir(Clinique c, FicheCliniqueRequest req) {
        c.setNom(req.nom().trim());
        c.setAdresse(req.adresse().trim());
        c.setLat(req.lat());
        c.setLng(req.lng());
        c.setTelephone(req.telephone() == null || req.telephone().isBlank() ? null : req.telephone().trim());
    }
}
