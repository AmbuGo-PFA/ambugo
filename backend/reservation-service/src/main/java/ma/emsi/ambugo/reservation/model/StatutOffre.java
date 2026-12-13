package ma.emsi.ambugo.reservation.model;

public enum StatutOffre {
    /** Envoyée par l'ambulancier, en attente du choix du client. */
    PROPOSEE,
    /** Choisie par le client : elle devient une réservation. */
    ACCEPTEE,
    /** Une autre offre a été choisie pour la même demande. */
    REFUSEE,
    /** Pas choisie dans les 3 minutes. */
    EXPIREE
}
