package ma.emsi.ambugo.reservation.repository;

import ma.emsi.ambugo.reservation.model.Demande;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DemandeRepository extends JpaRepository<Demande, Long> {
}
