package ma.emsi.ambugo.clinique.repository;

import ma.emsi.ambugo.clinique.model.Clinique;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CliniqueRepository extends JpaRepository<Clinique, Long> {

    Optional<Clinique> findByGestionnaireId(String gestionnaireId);

    boolean existsByGestionnaireId(String gestionnaireId);

    List<Clinique> findAllByOrderByNomAsc();
}
