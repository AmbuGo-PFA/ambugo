package ma.emsi.ambugo.demande.dto;

import ma.emsi.ambugo.demande.model.DemandeTransport;
import ma.emsi.ambugo.demande.model.StatutDemande;
import ma.emsi.ambugo.demande.model.TypeTransport;

import java.time.LocalDateTime;

public record DemandeDto(
        Long id,
        String clientId,
        String nomClient,
        String adresseDepart,
        Double latDepart,
        Double lngDepart,
        String adresseDestination,
        Double latDestination,
        Double lngDestination,
        Long cliniqueId,
        LocalDateTime dateSouhaitee,
        TypeTransport typeTransport,
        StatutDemande statut,
        LocalDateTime dateCreation
) {
    public static DemandeDto de(DemandeTransport d) {
        return new DemandeDto(d.getId(), d.getClientId(), d.getNomClient(),
                d.getAdresseDepart(), d.getLatDepart(), d.getLngDepart(),
                d.getAdresseDestination(), d.getLatDestination(), d.getLngDestination(),
                d.getCliniqueId(), d.getDateSouhaitee(), d.getTypeTransport(), d.getStatut(), d.getDateCreation());
    }
}
