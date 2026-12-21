package ma.emsi.ambugo.user.service;

import ma.emsi.ambugo.user.dto.ContactDto;
import ma.emsi.ambugo.user.dto.InscriptionRequest;
import ma.emsi.ambugo.user.dto.UtilisateurDto;
import ma.emsi.ambugo.user.keycloak.KeycloakAdminClient;
import ma.emsi.ambugo.user.model.Role;
import ma.emsi.ambugo.user.model.StatutCompte;
import ma.emsi.ambugo.user.model.Utilisateur;
import ma.emsi.ambugo.user.repository.UtilisateurRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@Service
public class UtilisateurService {

    private final UtilisateurRepository repo;
    private final KeycloakAdminClient keycloak;

    public UtilisateurService(UtilisateurRepository repo, KeycloakAdminClient keycloak) {
        this.repo = repo;
        this.keycloak = keycloak;
    }

    /**
     * Inscription : le compte est créé dans Keycloak (identité + mot de passe)
     * puis le profil métier est enregistré ici.
     * Client : actif tout de suite. Ambulancier et clinique : désactivés jusqu'à validation par l'admin.
     */
    @Transactional
    public UtilisateurDto inscrire(InscriptionRequest req) {
        String email = req.email().trim().toLowerCase();

        if (req.role() == Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Impossible de créer un compte administrateur");
        }
        if (req.role() == Role.AMBULANCIER && (req.matricule() == null || req.matricule().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le matricule est obligatoire pour un ambulancier");
        }
        if (repo.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cet email est déjà utilisé");
        }

        boolean actif = req.role() == Role.CLIENT;
        String keycloakId = keycloak.creerUtilisateur(email, req.prenom().trim(), req.nom().trim(), req.motDePasse(), actif);

        try {
            keycloak.attribuerRole(keycloakId, req.role().name());

            Utilisateur u = new Utilisateur();
            u.setKeycloakId(keycloakId);
            u.setNom(req.nom().trim());
            u.setPrenom(req.prenom().trim());
            u.setEmail(email);
            u.setTelephone(req.telephone());
            u.setRole(req.role());
            u.setStatut(actif ? StatutCompte.ACTIF : StatutCompte.EN_ATTENTE);
            u.setMatricule(req.role() == Role.AMBULANCIER ? req.matricule().trim() : null);
            return UtilisateurDto.de(repo.saveAndFlush(u));
        } catch (RuntimeException e) {
            // compensation : on ne laisse pas un compte Keycloak sans profil
            keycloak.supprimerUtilisateur(keycloakId);
            throw e;
        }
    }

    /**
     * Profil de l'utilisateur connecté. S'il n'existe pas encore en base
     * (ex. l'admin créé directement dans Keycloak), il est créé à partir du token.
     */
    @Transactional
    public UtilisateurDto moi(Jwt jwt) {
        return repo.findByKeycloakId(jwt.getSubject())
                .map(UtilisateurDto::de)
                .orElseGet(() -> UtilisateurDto.de(repo.save(depuisToken(jwt))));
    }

    /** Nom et téléphone des utilisateurs demandés (50 au plus), pour l'écran de l'autre partie. */
    @Transactional(readOnly = true)
    public List<ContactDto> contacts(List<String> keycloakIds) {
        if (keycloakIds == null || keycloakIds.isEmpty()) {
            return List.of();
        }
        if (keycloakIds.size() > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "50 utilisateurs au plus");
        }
        return repo.findByKeycloakIdIn(keycloakIds).stream().map(ContactDto::de).toList();
    }

    @Transactional(readOnly = true)
    public List<UtilisateurDto> enAttente() {
        return repo.findByStatutOrderByDateCreationAsc(StatutCompte.EN_ATTENTE).stream()
                .map(UtilisateurDto::de)
                .toList();
    }

    @Transactional
    public UtilisateurDto valider(Long id) {
        Utilisateur u = trouver(id);
        keycloak.changerActivation(u.getKeycloakId(), true);
        u.setStatut(StatutCompte.ACTIF);
        u.setMotifRefus(null);
        return UtilisateurDto.de(u);
    }

    @Transactional
    public UtilisateurDto refuser(Long id) {
        return refuser(id, null);
    }

    /** Refus avec un motif (montré à la personne si elle se réinscrit ou contacte l'équipe). */
    @Transactional
    public UtilisateurDto refuser(Long id, String motif) {
        Utilisateur u = trouver(id);
        keycloak.changerActivation(u.getKeycloakId(), false);
        u.setStatut(StatutCompte.REFUSE);
        u.setMotifRefus(motif == null || motif.isBlank() ? null : motif.trim());
        return UtilisateurDto.de(u);
    }

    private Utilisateur trouver(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable"));
    }

    private Utilisateur depuisToken(Jwt jwt) {
        Utilisateur u = new Utilisateur();
        u.setKeycloakId(jwt.getSubject());
        u.setEmail(jwt.getClaimAsString("email"));
        u.setPrenom(valeurOu(jwt.getClaimAsString("given_name"), "-"));
        u.setNom(valeurOu(jwt.getClaimAsString("family_name"), "-"));
        u.setRole(roleDepuisToken(jwt));
        u.setStatut(StatutCompte.ACTIF);
        return u;
    }

    private static Role roleDepuisToken(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess != null && realmAccess.get("roles") instanceof Collection<?> roles) {
            for (Role r : Role.values()) {
                if (roles.contains(r.name())) return r;
            }
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Aucun rôle AmbuGo dans le token");
    }

    private static String valeurOu(String valeur, String defaut) {
        return valeur == null || valeur.isBlank() ? defaut : valeur;
    }
}
