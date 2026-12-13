package ma.emsi.ambugo.reservation.repository;

import ma.emsi.ambugo.reservation.model.HistoriqueStatut;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistoriqueStatutRepository extends JpaRepository<HistoriqueStatut, Long> {

    List<HistoriqueStatut> findByReservationIdOrderByDateAsc(Long reservationId);
}
