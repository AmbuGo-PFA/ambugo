package ma.emsi.ambugo.clinique.model;

/** Étapes d'une demande d'admission (AMB-37). */
public enum StatutAdmission {
    /** Demande reçue, le client n'a pas encore réservé d'ambulancier : la clinique ne la voit pas. */
    EN_ATTENTE_RESERVATION,
    /** Réservation reçue avant la demande (ordre des messages Kafka) : on attend demande.creee. */
    EN_ATTENTE_DEMANDE,
    /** Le patient va être transporté : la clinique doit répondre. */
    EN_ATTENTE,
    ACCEPTEE,
    REFUSEE
}
