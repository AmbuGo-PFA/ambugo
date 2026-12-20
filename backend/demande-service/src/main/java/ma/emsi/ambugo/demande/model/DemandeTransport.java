package ma.emsi.ambugo.demande.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "demande_transport")
public class DemandeTransport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant Keycloak du client (claim "sub" du token). */
    @Column(name = "client_id", nullable = false, length = 64)
    private String clientId;

    /** Nom du client (prénom + nom du token), affiché à l'ambulancier et à la clinique. */
    @Column(name = "nom_client", length = 120)
    private String nomClient;

    @Column(name = "adresse_depart", nullable = false)
    private String adresseDepart;

    @Column(name = "lat_depart", nullable = false)
    private Double latDepart;

    @Column(name = "lng_depart", nullable = false)
    private Double lngDepart;

    @Column(name = "adresse_destination", nullable = false)
    private String adresseDestination;

    @Column(name = "lat_destination", nullable = false)
    private Double latDestination;

    @Column(name = "lng_destination", nullable = false)
    private Double lngDestination;

    /** Renseigné seulement si la destination est une clinique AmbuGo. */
    @Column(name = "clinique_id")
    private Long cliniqueId;

    @Column(name = "date_souhaitee", nullable = false)
    private LocalDateTime dateSouhaitee;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_transport", nullable = false, length = 20)
    private TypeTransport typeTransport;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutDemande statut;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private LocalDateTime dateCreation;

    @PrePersist
    void avantCreation() {
        dateCreation = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getClientId() { return clientId; }
    public void setClientId(String clientId) { this.clientId = clientId; }
    public String getNomClient() { return nomClient; }
    public void setNomClient(String nomClient) { this.nomClient = nomClient; }
    public String getAdresseDepart() { return adresseDepart; }
    public void setAdresseDepart(String adresseDepart) { this.adresseDepart = adresseDepart; }
    public Double getLatDepart() { return latDepart; }
    public void setLatDepart(Double latDepart) { this.latDepart = latDepart; }
    public Double getLngDepart() { return lngDepart; }
    public void setLngDepart(Double lngDepart) { this.lngDepart = lngDepart; }
    public String getAdresseDestination() { return adresseDestination; }
    public void setAdresseDestination(String adresseDestination) { this.adresseDestination = adresseDestination; }
    public Double getLatDestination() { return latDestination; }
    public void setLatDestination(Double latDestination) { this.latDestination = latDestination; }
    public Double getLngDestination() { return lngDestination; }
    public void setLngDestination(Double lngDestination) { this.lngDestination = lngDestination; }
    public Long getCliniqueId() { return cliniqueId; }
    public void setCliniqueId(Long cliniqueId) { this.cliniqueId = cliniqueId; }
    public LocalDateTime getDateSouhaitee() { return dateSouhaitee; }
    public void setDateSouhaitee(LocalDateTime dateSouhaitee) { this.dateSouhaitee = dateSouhaitee; }
    public TypeTransport getTypeTransport() { return typeTransport; }
    public void setTypeTransport(TypeTransport typeTransport) { this.typeTransport = typeTransport; }
    public StatutDemande getStatut() { return statut; }
    public void setStatut(StatutDemande statut) { this.statut = statut; }
    public LocalDateTime getDateCreation() { return dateCreation; }
}
