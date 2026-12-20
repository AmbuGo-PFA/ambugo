package ma.emsi.ambugo.ambulance.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Une demande transmise à un ambulancier proche (table créée par V1__creation_ambulance.sql).
 * On recopie ce qui est utile à l'écran : on ne lit jamais la base de demande-service.
 */
@Entity
@Table(name = "demande_proposee")
public class DemandeProposee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "demande_id", nullable = false)
    private Long demandeId;

    @Column(name = "ambulancier_id", nullable = false, length = 64)
    private String ambulancierId;

    @Column(name = "nom_client", length = 120)
    private String nomClient;

    @Column(name = "distance_km", nullable = false)
    private double distanceKm;

    @Column(name = "adresse_depart", nullable = false)
    private String adresseDepart;

    @Column(name = "adresse_destination", nullable = false)
    private String adresseDestination;

    @Column(name = "lat_depart", nullable = false)
    private double latDepart;

    @Column(name = "lng_depart", nullable = false)
    private double lngDepart;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_transport", nullable = false, length = 20)
    private TypeTransport typeTransport;

    @Column(name = "date_souhaitee", nullable = false)
    private LocalDateTime dateSouhaitee;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private LocalDateTime dateCreation;

    @PrePersist
    void avantCreation() {
        dateCreation = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getDemandeId() { return demandeId; }
    public void setDemandeId(Long demandeId) { this.demandeId = demandeId; }
    public String getAmbulancierId() { return ambulancierId; }
    public void setAmbulancierId(String ambulancierId) { this.ambulancierId = ambulancierId; }
    public String getNomClient() { return nomClient; }
    public void setNomClient(String nomClient) { this.nomClient = nomClient; }
    public double getDistanceKm() { return distanceKm; }
    public void setDistanceKm(double distanceKm) { this.distanceKm = distanceKm; }
    public String getAdresseDepart() { return adresseDepart; }
    public void setAdresseDepart(String adresseDepart) { this.adresseDepart = adresseDepart; }
    public String getAdresseDestination() { return adresseDestination; }
    public void setAdresseDestination(String adresseDestination) { this.adresseDestination = adresseDestination; }
    public double getLatDepart() { return latDepart; }
    public void setLatDepart(double latDepart) { this.latDepart = latDepart; }
    public double getLngDepart() { return lngDepart; }
    public void setLngDepart(double lngDepart) { this.lngDepart = lngDepart; }
    public TypeTransport getTypeTransport() { return typeTransport; }
    public void setTypeTransport(TypeTransport typeTransport) { this.typeTransport = typeTransport; }
    public LocalDateTime getDateSouhaitee() { return dateSouhaitee; }
    public void setDateSouhaitee(LocalDateTime dateSouhaitee) { this.dateSouhaitee = dateSouhaitee; }
    public LocalDateTime getDateCreation() { return dateCreation; }
}
