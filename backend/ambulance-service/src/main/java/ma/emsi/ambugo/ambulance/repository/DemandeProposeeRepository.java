package ma.emsi.ambugo.ambulance.repository;

import ma.emsi.ambugo.ambulance.model.DemandeProposee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface DemandeProposeeRepository extends JpaRepository<DemandeProposee, Long> {

    /** Vrai si cette demande a déjà été traitée (message Kafka reçu deux fois). */
    boolean existsByDemandeId(Long demandeId);

    /** Les demandes proposées à un ambulancier, à partir d'une date, les plus proches dans le temps d'abord. */
    List<DemandeProposee> findByAmbulancierIdAndDateSouhaiteeAfterOrderByDateSouhaiteeAsc(
            String ambulancierId, LocalDateTime depuis);
}
