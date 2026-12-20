package ma.emsi.ambugo.clinique.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "admission")
public class Admission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant de la demande de transport (demande-service). */
    @Column(name = "demande_id", nullable = false, unique = true)
    private Long demandeId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "clinique_id")
    private Clinique clinique;

    /** Identifiant Keycloak du client : lui seul voit la réponse de la clinique. */
    @Column(name = "client_id", length = 64)
    private String clientId;

    /** Nom du patient (le client qui a fait la demande). */
    @Column(name = "nom_client", length = 120)
    private String nomClient;

    /** Nom de l'ambulancier choisi, reçu avec reservation.confirmee. */
    @Column(name = "nom_ambulancier", length = 120)
    private String nomAmbulancier;

    @Column(name = "adresse_depart")
    private String adresseDepart;

    @Column(name = "type_transport", length = 20)
    private String typeTransport;

    @Column(name = "date_souhaitee")
    private LocalDateTime dateSouhaitee;

    @Column(name = "reservation_id")
    private Long reservationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatutAdmission statut;

    /** Service où le patient est admis (choisi par la clinique en acceptant). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "specialite_id")
    private Specialite specialite;

    @Column(name = "motif_refus")
    private String motifRefus;

    @Column(name = "date_reception", nullable = false, updatable = false)
    private LocalDateTime dateReception;

    @Column(name = "date_reponse")
    private LocalDateTime dateReponse;

    @PrePersist
    void avantCreation() {
        dateReception = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getDemandeId() { return demandeId; }
    public void setDemandeId(Long demandeId) { this.demandeId = demandeId; }
    public Clinique getClinique() { return clinique; }
    public void setClinique(Clinique clinique) { this.clinique = clinique; }
    public String getClientId() { return clientId; }
    public void setClientId(String clientId) { this.clientId = clientId; }
    public String getAdresseDepart() { return adresseDepart; }
    public void setAdresseDepart(String adresseDepart) { this.adresseDepart = adresseDepart; }
    public String getTypeTransport() { return typeTransport; }
    public void setTypeTransport(String typeTransport) { this.typeTransport = typeTransport; }
    public LocalDateTime getDateSouhaitee() { return dateSouhaitee; }
    public void setDateSouhaitee(LocalDateTime dateSouhaitee) { this.dateSouhaitee = dateSouhaitee; }
    public Long getReservationId() { return reservationId; }
    public void setReservationId(Long reservationId) { this.reservationId = reservationId; }
    public StatutAdmission getStatut() { return statut; }
    public void setStatut(StatutAdmission statut) { this.statut = statut; }
    public Specialite getSpecialite() { return specialite; }
    public void setSpecialite(Specialite specialite) { this.specialite = specialite; }
    public String getMotifRefus() { return motifRefus; }
    public void setMotifRefus(String motifRefus) { this.motifRefus = motifRefus; }
    public LocalDateTime getDateReception() { return dateReception; }
    public LocalDateTime getDateReponse() { return dateReponse; }
    public void setDateReponse(LocalDateTime dateReponse) { this.dateReponse = dateReponse; }

    public String getNomClient() { return nomClient; }
    public void setNomClient(String nomClient) { this.nomClient = nomClient; }
    public String getNomAmbulancier() { return nomAmbulancier; }
    public void setNomAmbulancier(String nomAmbulancier) { this.nomAmbulancier = nomAmbulancier; }
}
