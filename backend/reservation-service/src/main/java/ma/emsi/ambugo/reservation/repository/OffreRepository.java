package ma.emsi.ambugo.reservation.repository;

import ma.emsi.ambugo.reservation.model.Offre;
import ma.emsi.ambugo.reservation.model.StatutOffre;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface OffreRepository extends JpaRepository<Offre, Long> {

    boolean existsByDemandeIdAndAmbulancierId(Long demandeId, String ambulancierId);

    boolean existsByDemandeIdAndStatut(Long demandeId, StatutOffre statut);

    List<Offre> findByAmbulancierIdOrderByDateCreationDesc(String ambulancierId);

    List<Offre> findByDemandeId(Long demandeId);

    /**
     * Note moyenne et nombre d'avis de chaque ambulancier (table avis, remplie par AMB-35).
     * Chaque ligne : [ambulancier_id, moyenne, nombre].
     */
    @Query(value = "SELECT ambulancier_id, AVG(note), COUNT(*) FROM avis "
            + "WHERE ambulancier_id IN (:ambulanciers) GROUP BY ambulancier_id", nativeQuery = true)
    List<Object[]> notesDesAmbulanciers(@Param("ambulanciers") Collection<String> ambulanciers);
}
