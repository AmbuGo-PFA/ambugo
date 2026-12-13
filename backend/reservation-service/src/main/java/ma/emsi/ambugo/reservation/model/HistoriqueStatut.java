package ma.emsi.ambugo.reservation.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Une étape franchie par une mission, avec sa date (table V1). */
@Entity
@Table(name = "historique_statut")
public class HistoriqueStatut {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reservation_id", nullable = false)
    private Long reservationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutMission statut;

    @Column(nullable = false)
    private LocalDateTime date;

    protected HistoriqueStatut() {
    }

    public HistoriqueStatut(Long reservationId, StatutMission statut) {
        this.reservationId = reservationId;
        this.statut = statut;
        this.date = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getReservationId() { return reservationId; }
    public StatutMission getStatut() { return statut; }
    public LocalDateTime getDate() { return date; }
}
