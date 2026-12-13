package ma.emsi.ambugo.reservation.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Prix proposé librement par un ambulancier pour une demande (tables V1 + V2). */
@Entity
@Table(name = "offre")
public class Offre {

    /** Une offre reste valable 3 minutes. */
    public static final int VALIDITE_MINUTES = 3;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "demande_id", nullable = false)
    private Long demandeId;

    @Column(name = "ambulancier_id", nullable = false, length = 64)
    private String ambulancierId;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal prix;

    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutOffre statut;

    @Column(name = "date_expiration", nullable = false)
    private LocalDateTime dateExpiration;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private LocalDateTime dateCreation;

    @Column(name = "nom_ambulancier", length = 120)
    private String nomAmbulancier;

    @Column(name = "distance_km")
    private Double distanceKm;

    @PrePersist
    void avantCreation() {
        dateCreation = LocalDateTime.now();
        if (dateExpiration == null) {
            dateExpiration = dateCreation.plusMinutes(VALIDITE_MINUTES);
        }
    }

    /** Proposée et pas encore expirée. */
    public boolean estValable() {
        return statut == StatutOffre.PROPOSEE && dateExpiration.isAfter(LocalDateTime.now());
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getDemandeId() { return demandeId; }
    public void setDemandeId(Long demandeId) { this.demandeId = demandeId; }
    public String getAmbulancierId() { return ambulancierId; }
    public void setAmbulancierId(String ambulancierId) { this.ambulancierId = ambulancierId; }
    public BigDecimal getPrix() { return prix; }
    public void setPrix(BigDecimal prix) { this.prix = prix; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public StatutOffre getStatut() { return statut; }
    public void setStatut(StatutOffre statut) { this.statut = statut; }
    public LocalDateTime getDateExpiration() { return dateExpiration; }
    public void setDateExpiration(LocalDateTime dateExpiration) { this.dateExpiration = dateExpiration; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public String getNomAmbulancier() { return nomAmbulancier; }
    public void setNomAmbulancier(String nomAmbulancier) { this.nomAmbulancier = nomAmbulancier; }
    public Double getDistanceKm() { return distanceKm; }
    public void setDistanceKm(Double distanceKm) { this.distanceKm = distanceKm; }
}
