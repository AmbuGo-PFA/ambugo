package ma.emsi.ambugo.reservation.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

/**
 * Appel REST à ambulance-service (trouvé par son nom dans Eureka).
 * Le token de l'ambulancier connecté est transmis (voir TransmissionToken) :
 * ambulance-service renvoie donc les demandes proposées à CET ambulancier.
 */
@FeignClient(name = "ambulance-service")
public interface AmbulanceClient {

    @GetMapping("/api/ambulances/demandes-proches")
    List<DemandeProche> demandesProches();
}
