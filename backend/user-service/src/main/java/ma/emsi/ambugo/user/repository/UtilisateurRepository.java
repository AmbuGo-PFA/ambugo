package ma.emsi.ambugo.user.repository;

import ma.emsi.ambugo.user.model.StatutCompte;
import ma.emsi.ambugo.user.model.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {
    Optional<Utilisateur> findByKeycloakId(String keycloakId);
    boolean existsByEmail(String email);
    boolean existsByImmatriculationAndStatutNot(String immatriculation, StatutCompte statut);
    List<Utilisateur> findByKeycloakIdIn(Collection<String> keycloakIds);
    List<Utilisateur> findByStatutOrderByDateCreationAsc(StatutCompte statut);
}
