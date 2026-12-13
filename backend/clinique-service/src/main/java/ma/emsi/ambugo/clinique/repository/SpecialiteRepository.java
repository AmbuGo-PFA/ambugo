package ma.emsi.ambugo.clinique.repository;

import ma.emsi.ambugo.clinique.model.Specialite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SpecialiteRepository extends JpaRepository<Specialite, Long> {

    List<Specialite> findByCliniqueIdOrderByNomAsc(Long cliniqueId);

    /** Ne trouve la spécialité que si elle appartient bien à cette clinique. */
    Optional<Specialite> findByIdAndCliniqueId(Long id, Long cliniqueId);

    boolean existsByCliniqueIdAndNomIgnoreCase(Long cliniqueId, String nom);

    boolean existsByCliniqueIdAndNomIgnoreCaseAndIdNot(Long cliniqueId, String nom, Long id);
}
