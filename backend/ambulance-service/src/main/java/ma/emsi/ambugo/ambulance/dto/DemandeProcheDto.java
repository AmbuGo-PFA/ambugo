package ma.emsi.ambugo.ambulance.dto;

import ma.emsi.ambugo.ambulance.model.DemandeProposee;
import ma.emsi.ambugo.ambulance.model.TypeTransport;

import java.time.Duration;
import java.time.LocalDateTime;

/** Une demande proche, telle que l'ambulancier la voit (GET /api/ambulances/demandes-proches). */
public record DemandeProcheDto(
        Long demandeId,
        String nomClient,
        String adresseDepart,
        String adresseDestination,
        double latDepart,
        double lngDepart,
        double distanceKm,
        TypeTransport typeTransport,
        LocalDateTime dateSouhaitee,
        LocalDateTime recueLe,
        // depuis combien de secondes la demande est arrivée (calculé par le serveur, pour « Nouvelle »)
        long secondesDepuisReception
) {
    public static DemandeProcheDto de(DemandeProposee p) {
        return new DemandeProcheDto(p.getDemandeId(), p.getNomClient(), p.getAdresseDepart(), p.getAdresseDestination(),
                p.getLatDepart(), p.getLngDepart(), Math.round(p.getDistanceKm() * 10) / 10.0,
                p.getTypeTransport(), p.getDateSouhaitee(), p.getDateCreation(),
                p.getDateCreation() == null ? 0
                        : Math.max(0, Duration.between(p.getDateCreation(), LocalDateTime.now()).getSeconds()));
    }
}
