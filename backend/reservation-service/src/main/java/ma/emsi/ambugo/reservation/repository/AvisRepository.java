package ma.emsi.ambugo.reservation.repository;

import ma.emsi.ambugo.reservation.model.Avis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AvisRepository extends JpaRepository<Avis, Long> {

    boolean existsByReservationId(Long reservationId);

    Optional<Avis> findByReservationId(Long reservationId);

    /** Une seule ligne : [moyenne des notes (null si aucun avis), nombre d'avis]. */
    @Query("SELECT AVG(a.note), COUNT(a) FROM Avis a WHERE a.ambulancierId = :ambulancierId")
    List<Object[]> resume(@Param("ambulancierId") String ambulancierId);
}
