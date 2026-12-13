package ma.emsi.ambugo.reservation.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Réservation d'une demande à partir de l'offre choisie par le client (table V1).
 * Deux protections contre les réservations en double :
 *  - demande_id est UNIQUE en base : une seule réservation par demande ;
 *  - @Version (verrou optimiste) : si deux mises à jour partent de la même version,
 *    la seconde est rejetée au lieu d'écraser la première.
 */
@Entity
@Table(name = "reservation")
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "demande_id", nullable = false, unique = true)
    private Long demandeId;

    @Column(name = "offre_id", nullable = false, unique = true)
    private Long offreId;

    @Column(name = "client_id", nullable = false, length = 64)
    private String clientId;

    @Column(name = "ambulancier_id", nullable = false, length = 64)
    private String ambulancierId;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal prix;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutMission statut;

    @Version
    @Column(nullable = false)
    private Long version;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private LocalDateTime dateCreation;

    @PrePersist
    void avantCreation() {
        dateCreation = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getDemandeId() { return demandeId; }
    public void setDemandeId(Long demandeId) { this.demandeId = demandeId; }
    public Long getOffreId() { return offreId; }
    public void setOffreId(Long offreId) { this.offreId = offreId; }
    public String getClientId() { return clientId; }
    public void setClientId(String clientId) { this.clientId = clientId; }
    public String getAmbulancierId() { return ambulancierId; }
    public void setAmbulancierId(String ambulancierId) { this.ambulancierId = ambulancierId; }
    public BigDecimal getPrix() { return prix; }
    public void setPrix(BigDecimal prix) { this.prix = prix; }
    public StatutMission getStatut() { return statut; }
    public void setStatut(StatutMission statut) { this.statut = statut; }
    public Long getVersion() { return version; }
    public LocalDateTime getDateCreation() { return dateCreation; }
}
