package ma.emsi.ambugo.reservation.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Copie locale d'une demande (table V3). L'id est celui de demande-service, il n'est pas généré ici. */
@Entity
@Table(name = "demande")
public class Demande {

    @Id
    private Long id;

    @Column(name = "client_id", nullable = false, length = 64)
    private String clientId;

    @Column(name = "nom_client", length = 120)
    private String nomClient;

    @Column(name = "adresse_depart")
    private String adresseDepart;

    @Column(name = "adresse_destination")
    private String adresseDestination;

    @Column(name = "type_transport", length = 20)
    private String typeTransport;

    @Column(name = "date_souhaitee")
    private LocalDateTime dateSouhaitee;

    @Column(name = "date_reception", nullable = false, updatable = false)
    private LocalDateTime dateReception;

    protected Demande() {
    }

    public Demande(Long id, String clientId, String typeTransport, LocalDateTime dateSouhaitee) {
        this.id = id;
        this.clientId = clientId;
        this.typeTransport = typeTransport;
        this.dateSouhaitee = dateSouhaitee;
        this.dateReception = LocalDateTime.now();
    }

    /** Avec le nom du client et le trajet, affichés dans les missions et les offres. */
    public Demande(Long id, String clientId, String nomClient, String adresseDepart, String adresseDestination,
                   String typeTransport, LocalDateTime dateSouhaitee) {
        this(id, clientId, typeTransport, dateSouhaitee);
        this.nomClient = nomClient;
        this.adresseDepart = adresseDepart;
        this.adresseDestination = adresseDestination;
    }

    public Long getId() { return id; }
    public String getNomClient() { return nomClient; }
    public String getAdresseDepart() { return adresseDepart; }
    public String getAdresseDestination() { return adresseDestination; }
    public String getClientId() { return clientId; }
    public String getTypeTransport() { return typeTransport; }
    public LocalDateTime getDateSouhaitee() { return dateSouhaitee; }
    public LocalDateTime getDateReception() { return dateReception; }
}
