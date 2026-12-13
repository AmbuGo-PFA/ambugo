package ma.emsi.ambugo.clinique.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "clinique")
public class Clinique {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant Keycloak du gestionnaire (claim "sub" du token). Une clinique par gestionnaire. */
    @Column(name = "gestionnaire_id", nullable = false, unique = true, length = 64)
    private String gestionnaireId;

    @Column(nullable = false, length = 150)
    private String nom;

    @Column(nullable = false)
    private String adresse;

    @Column(nullable = false)
    private Double lat;

    @Column(nullable = false)
    private Double lng;

    @Column(length = 30)
    private String telephone;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private LocalDateTime dateCreation;

    /** AMB-34 : les spécialités et leurs lits, triées par nom. */
    @OneToMany(mappedBy = "clinique")
    @OrderBy("nom ASC")
    private List<Specialite> specialites = new ArrayList<>();

    @PrePersist
    void avantCreation() {
        dateCreation = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getGestionnaireId() { return gestionnaireId; }
    public void setGestionnaireId(String gestionnaireId) { this.gestionnaireId = gestionnaireId; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getAdresse() { return adresse; }
    public void setAdresse(String adresse) { this.adresse = adresse; }
    public Double getLat() { return lat; }
    public void setLat(Double lat) { this.lat = lat; }
    public Double getLng() { return lng; }
    public void setLng(Double lng) { this.lng = lng; }
    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public List<Specialite> getSpecialites() { return specialites; }
}
