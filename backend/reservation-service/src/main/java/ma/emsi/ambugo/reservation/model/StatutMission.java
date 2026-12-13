package ma.emsi.ambugo.reservation.model;

/** Étapes d'une mission, dans l'ordre (AMB-36 fait avancer de l'une à la suivante). */
public enum StatutMission {
    CONFIRMEE,
    EN_ROUTE,
    PRIS_EN_CHARGE,
    ARRIVE,
    TERMINEE,
    ANNULEE
}
