package ma.emsi.ambugo.reservation.client;

/** Ce qu'on lit dans la réponse de GET /api/ambulances/demandes-proches (ambulance-service). */
public record DemandeProche(Long demandeId, double distanceKm) {}
