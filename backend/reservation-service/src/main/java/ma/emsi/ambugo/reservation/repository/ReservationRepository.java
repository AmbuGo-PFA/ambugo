package ma.emsi.ambugo.reservation.repository;

import ma.emsi.ambugo.reservation.model.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    boolean existsByDemandeId(Long demandeId);

    List<Reservation> findByClientIdOrderByDateCreationDesc(String clientId);

    List<Reservation> findByAmbulancierIdOrderByDateCreationDesc(String ambulancierId);

    /** Supervision : les 20 dernières réservations. */
    List<Reservation> findTop20ByOrderByDateCreationDesc();
}
