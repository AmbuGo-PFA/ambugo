package ma.emsi.ambugo.ambulance.repository;

import ma.emsi.ambugo.ambulance.model.Ambulance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AmbulanceRepository extends JpaRepository<Ambulance, Long> {

    Optional<Ambulance> findByAmbulancierId(String ambulancierId);

    boolean existsByAmbulancierId(String ambulancierId);

    boolean existsByImmatriculation(String immatriculation);

    /** Ambulances disponibles dont la position a été envoyée après la date donnée. */
    List<Ambulance> findByDisponibleTrueAndDatePositionAfter(LocalDateTime depuis);
}
