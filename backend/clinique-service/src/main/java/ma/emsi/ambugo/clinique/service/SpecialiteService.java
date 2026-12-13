package ma.emsi.ambugo.clinique.service;

import ma.emsi.ambugo.clinique.dto.SpecialiteDto;
import ma.emsi.ambugo.clinique.dto.SpecialiteRequest;
import ma.emsi.ambugo.clinique.model.Clinique;
import ma.emsi.ambugo.clinique.model.Specialite;
import ma.emsi.ambugo.clinique.repository.CliniqueRepository;
import ma.emsi.ambugo.clinique.repository.SpecialiteRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * AMB-34 : le gestionnaire gère les spécialités et les lits de SA clinique.
 * La clinique est toujours retrouvée à partir du token : il ne peut pas toucher celle d'un autre.
 */
@Service
public class SpecialiteService {

    private static final String DEJA_PRESENTE = "Cette spécialité existe déjà dans votre clinique";

    private final SpecialiteRepository repo;
    private final CliniqueRepository cliniques;

    public SpecialiteService(SpecialiteRepository repo, CliniqueRepository cliniques) {
        this.repo = repo;
        this.cliniques = cliniques;
    }

    @Transactional(readOnly = true)
    public List<SpecialiteDto> lister(String gestionnaireId) {
        Clinique c = maClinique(gestionnaireId);
        return repo.findByCliniqueIdOrderByNomAsc(c.getId()).stream()
                .map(SpecialiteDto::de)
                .toList();
    }

    @Transactional
    public SpecialiteDto ajouter(SpecialiteRequest req, String gestionnaireId) {
        Clinique c = maClinique(gestionnaireId);
        String nom = req.nom().trim();
        verifierLits(req.litsTotal(), req.litsLibres());
        if (repo.existsByCliniqueIdAndNomIgnoreCase(c.getId(), nom)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, DEJA_PRESENTE);
        }
        Specialite s = new Specialite();
        s.setClinique(c);
        s.setNom(nom);
        s.setLitsTotal(req.litsTotal());
        s.setLitsLibres(req.litsLibres());
        try {
            return SpecialiteDto.de(repo.saveAndFlush(s));
        } catch (DataIntegrityViolationException e) {
            // deux ajouts du même nom au même moment : l'index unique de la base tranche
            throw new ResponseStatusException(HttpStatus.CONFLICT, DEJA_PRESENTE);
        }
    }

    @Transactional
    public SpecialiteDto modifier(Long id, SpecialiteRequest req, String gestionnaireId) {
        Clinique c = maClinique(gestionnaireId);
        Specialite s = trouver(id, c);
        String nom = req.nom().trim();
        verifierLits(req.litsTotal(), req.litsLibres());
        if (repo.existsByCliniqueIdAndNomIgnoreCaseAndIdNot(c.getId(), nom, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, DEJA_PRESENTE);
        }
        s.setNom(nom);
        s.setLitsTotal(req.litsTotal());
        s.setLitsLibres(req.litsLibres());
        return SpecialiteDto.de(s);
    }

    /** Les boutons - et + : seul le nombre de lits libres change. */
    @Transactional
    public SpecialiteDto changerLitsLibres(Long id, int litsLibres, String gestionnaireId) {
        Specialite s = trouver(id, maClinique(gestionnaireId));
        verifierLits(s.getLitsTotal(), litsLibres);
        s.setLitsLibres(litsLibres);
        return SpecialiteDto.de(s);
    }

    @Transactional
    public void supprimer(Long id, String gestionnaireId) {
        repo.delete(trouver(id, maClinique(gestionnaireId)));
    }

    private Clinique maClinique(String gestionnaireId) {
        return cliniques.findByGestionnaireId(gestionnaireId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Aucune clinique enregistrée : créez d'abord la fiche de votre clinique"));
    }

    /** 404 aussi quand la spécialité existe mais appartient à une autre clinique. */
    private Specialite trouver(Long id, Clinique c) {
        return repo.findByIdAndCliniqueId(id, c.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Spécialité introuvable"));
    }

    private static void verifierLits(int litsTotal, int litsLibres) {
        if (litsLibres > litsTotal) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Les lits libres ne peuvent pas dépasser le nombre total de lits");
        }
    }
}
