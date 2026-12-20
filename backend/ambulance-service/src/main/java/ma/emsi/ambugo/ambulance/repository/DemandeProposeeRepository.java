package ma.emsi.ambugo.ambulance.repository;

import ma.emsi.ambugo.ambulance.model.DemandeProposee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface DemandeProposeeRepository extends JpaRepository<DemandeProposee, Long> {

    /** Vrai si cette demande a déjà été traitée (message Kafka reçu deux fois). */
    boolean existsByDemandeId(Long demandeId);

    /** Les demandes proposées à un ambulancier, à partir d'une date, la dernière reçue d'abord. */
    List<DemandeProposee> findByAmbulancierIdAndDateSouhaiteeAfterOrderByDateCreationDesc(
            String ambulancierId, LocalDateTime depuis);

    /** Supprime les propositions d'une demande (elle a été réservée). Renvoie le nombre de lignes. */
    long deleteByDemandeId(Long demandeId);
}
