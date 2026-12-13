package ma.emsi.ambugo.clinique.repository;

import ma.emsi.ambugo.clinique.model.Admission;
import ma.emsi.ambugo.clinique.model.StatutAdmission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AdmissionRepository extends JpaRepository<Admission, Long> {

    Optional<Admission> findByDemandeId(Long demandeId);

    /** Ne trouve l'admission que si elle appartient bien à cette clinique. */
    Optional<Admission> findByIdAndCliniqueId(Long id, Long cliniqueId);

    List<Admission> findByCliniqueIdAndStatutInOrderByDateReceptionDesc(Long cliniqueId,
                                                                          Collection<StatutAdmission> statuts);
}
