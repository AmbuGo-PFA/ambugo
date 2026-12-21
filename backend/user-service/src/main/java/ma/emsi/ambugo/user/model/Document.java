package ma.emsi.ambugo.user.model;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Une pièce justificative (photo ou PDF). Le fichier est rangé sur le disque du service
 * (dossier ambugo.documents.dossier) ; la base garde seulement sa description.
 */
@Entity
@Table(name = "document")
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "utilisateur_id", nullable = false)
    private Long utilisateurId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TypeDocument type;

    /** Nom d'origine du fichier, pour l'affichage seulement. */
    @Column(name = "nom_fichier", nullable = false)
    private String nomFichier;

    @Column(name = "type_contenu", nullable = false, length = 60)
    private String typeContenu;

    @Column(nullable = false)
    private long taille;

    /** Chemin relatif dans le dossier des documents (jamais choisi par l'utilisateur). */
    @Column(nullable = false)
    private String chemin;

    /** Pour l'assurance : date de fin de validité. */
    @Column(name = "date_expiration")
    private LocalDate dateExpiration;

    @Column(name = "date_depot", nullable = false, updatable = false)
    private LocalDateTime dateDepot;

    @PrePersist
    void avantCreation() {
        if (dateDepot == null) dateDepot = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getUtilisateurId() { return utilisateurId; }
    public void setUtilisateurId(Long utilisateurId) { this.utilisateurId = utilisateurId; }
    public TypeDocument getType() { return type; }
    public void setType(TypeDocument type) { this.type = type; }
    public String getNomFichier() { return nomFichier; }
    public void setNomFichier(String nomFichier) { this.nomFichier = nomFichier; }
    public String getTypeContenu() { return typeContenu; }
    public void setTypeContenu(String typeContenu) { this.typeContenu = typeContenu; }
    public long getTaille() { return taille; }
    public void setTaille(long taille) { this.taille = taille; }
    public String getChemin() { return chemin; }
    public void setChemin(String chemin) { this.chemin = chemin; }
    public LocalDate getDateExpiration() { return dateExpiration; }
    public void setDateExpiration(LocalDate dateExpiration) { this.dateExpiration = dateExpiration; }
    public LocalDateTime getDateDepot() { return dateDepot; }
}
