package ma.emsi.ambugo.user.service;

import ma.emsi.ambugo.user.dto.DocumentDto;
import ma.emsi.ambugo.user.dto.InfosAmbulance;
import ma.emsi.ambugo.user.dto.InscriptionRequest;
import ma.emsi.ambugo.user.dto.UtilisateurDto;
import ma.emsi.ambugo.user.keycloak.KeycloakAdminClient;
import ma.emsi.ambugo.user.model.Document;
import ma.emsi.ambugo.user.model.Role;
import ma.emsi.ambugo.user.model.StatutCompte;
import ma.emsi.ambugo.user.model.TypeDocument;
import ma.emsi.ambugo.user.model.Utilisateur;
import ma.emsi.ambugo.user.repository.DocumentRepository;
import ma.emsi.ambugo.user.repository.UtilisateurRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Dossier de l'ambulancier : inscription avec son ambulance et ses pièces (carte grise, permis,
 * assurance…), puis consultation des pièces par l'administrateur avant validation.
 */
@Service
public class DossierAmbulancierService {

    private static final Set<String> TYPES_AMBULANCE = Set.of("ASSIS", "ALLONGE", "MEDICALISE");

    private final UtilisateurService utilisateurs;
    private final UtilisateurRepository repo;
    private final DocumentRepository documents;
    private final StockageDocuments stockage;
    private final KeycloakAdminClient keycloak;

    public DossierAmbulancierService(UtilisateurService utilisateurs, UtilisateurRepository repo,
                                     DocumentRepository documents, StockageDocuments stockage,
                                     KeycloakAdminClient keycloak) {
        this.utilisateurs = utilisateurs;
        this.repo = repo;
        this.documents = documents;
        this.stockage = stockage;
        this.keycloak = keycloak;
    }

    /**
     * Inscription d'un ambulancier. Tout est vérifié AVANT de créer le compte Keycloak
     * (format de la plaque, plaque libre, pièces obligatoires, types de fichiers) ;
     * si l'enregistrement des pièces échoue ensuite, le compte et les fichiers sont supprimés.
     */
    @Transactional
    public UtilisateurDto inscrire(InscriptionRequest req, InfosAmbulance infos, Map<TypeDocument, MultipartFile> fichiers) {
        if (req.role() != Role.AMBULANCIER) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ce formulaire est réservé aux ambulanciers");
        }
        String plaque = Immatriculation.normaliser(infos.immatriculation());
        if (plaque == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Immatriculation invalide : numéro, lettre, région (ex. 12345-A-6 ou 12345-أ-6)");
        }
        if (!TYPES_AMBULANCE.contains(infos.typeAmbulance())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Type d'ambulance inconnu");
        }
        if (repo.existsByImmatriculationAndStatutNot(plaque, StatutCompte.REFUSE)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette immatriculation est déjà utilisée par un autre ambulancier");
        }

        // pièces : on vérifie tout avant de créer quoi que ce soit
        Map<TypeDocument, String> typesContenu = new EnumMap<>(TypeDocument.class);
        for (TypeDocument type : TypeDocument.values()) {
            MultipartFile f = fichiers.get(type);
            if (f == null || f.isEmpty()) {
                if (type.isObligatoire()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, type.getLibelle() + " : pièce obligatoire");
                }
                continue;
            }
            typesContenu.put(type, stockage.verifier(f, type.getLibelle()));
        }

        UtilisateurDto cree = utilisateurs.inscrire(req);
        Utilisateur u = repo.findById(cree.id()).orElseThrow();
        try {
            u.setImmatriculation(plaque);
            u.setTypeAmbulance(infos.typeAmbulance());
            for (Map.Entry<TypeDocument, String> e : typesContenu.entrySet()) {
                MultipartFile f = fichiers.get(e.getKey());
                Document d = new Document();
                d.setUtilisateurId(u.getId());
                d.setType(e.getKey());
                d.setNomFichier(nomAffichable(f.getOriginalFilename()));
                d.setTypeContenu(e.getValue());
                d.setTaille(f.getSize());
                d.setChemin(stockage.enregistrer(u.getId(), f, e.getValue()));
                if (e.getKey() == TypeDocument.ASSURANCE) {
                    d.setDateExpiration(infos.dateExpirationAssurance());
                }
                documents.save(d);
            }
            return UtilisateurDto.de(repo.saveAndFlush(u));
        } catch (RuntimeException e) {
            // compensation : ni compte Keycloak ni fichiers orphelins (la base est annulée par la transaction)
            stockage.supprimerTout(u.getId());
            keycloak.supprimerUtilisateur(u.getKeycloakId());
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public List<DocumentDto> documents(Long utilisateurId) {
        return documents.findByUtilisateurIdOrderByTypeAsc(utilisateurId).stream().map(DocumentDto::de).toList();
    }

    /** Le document et le contenu de son fichier (administrateur). */
    @Transactional(readOnly = true)
    public Fichier fichier(Long documentId) {
        Document d = documents.findById(documentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document introuvable"));
        return new Fichier(d.getNomFichier(), d.getTypeContenu(), stockage.lire(d.getChemin()));
    }

    public record Fichier(String nom, String typeContenu, byte[] contenu) {}

    /** Garde seulement le nom (pas de chemin), sans caractères spéciaux, 100 caractères au plus. */
    static String nomAffichable(String original) {
        if (original == null || original.isBlank()) return "document";
        String nom = original.replace('\\', '/');
        nom = nom.substring(nom.lastIndexOf('/') + 1).replaceAll("[^\\p{L}\\p{N}._ -]", "_");
        return nom.length() > 100 ? nom.substring(nom.length() - 100) : nom;
    }
}
