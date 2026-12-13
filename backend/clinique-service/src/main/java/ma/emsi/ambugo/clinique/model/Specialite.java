package ma.emsi.ambugo.clinique.model;

import jakarta.persistence.*;

@Entity
@Table(name = "specialite")
public class Specialite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "clinique_id", nullable = false)
    private Clinique clinique;

    @Column(nullable = false, length = 100)
    private String nom;

    @Column(name = "lits_total", nullable = false)
    private Integer litsTotal;

    @Column(name = "lits_libres", nullable = false)
    private Integer litsLibres;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Clinique getClinique() { return clinique; }
    public void setClinique(Clinique clinique) { this.clinique = clinique; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public Integer getLitsTotal() { return litsTotal; }
    public void setLitsTotal(Integer litsTotal) { this.litsTotal = litsTotal; }
    public Integer getLitsLibres() { return litsLibres; }
    public void setLitsLibres(Integer litsLibres) { this.litsLibres = litsLibres; }
}
