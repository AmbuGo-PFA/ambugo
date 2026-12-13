package ma.emsi.ambugo.reservation.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Note du client sur l'ambulancier, une seule par réservation (table V1, reservation_id UNIQUE). */
@Entity
@Table(name = "avis")
public class Avis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reservation_id", nullable = false, unique = true)
    private Long reservationId;

    @Column(name = "client_id", nullable = false, length = 64)
    private String clientId;

    @Column(name = "ambulancier_id", nullable = false, length = 64)
    private String ambulancierId;

    @Column(nullable = false)
    private short note;

    @Column(length = 500)
    private String commentaire;

    @Column(nullable = false)
    private LocalDateTime date;

    protected Avis() {
    }

    public Avis(Long reservationId, String clientId, String ambulancierId, int note, String commentaire) {
        this.reservationId = reservationId;
        this.clientId = clientId;
        this.ambulancierId = ambulancierId;
        this.note = (short) note;
        this.commentaire = commentaire;
        this.date = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getReservationId() { return reservationId; }
    public String getClientId() { return clientId; }
    public String getAmbulancierId() { return ambulancierId; }
    public int getNote() { return note; }
    public String getCommentaire() { return commentaire; }
    public LocalDateTime getDate() { return date; }
}
