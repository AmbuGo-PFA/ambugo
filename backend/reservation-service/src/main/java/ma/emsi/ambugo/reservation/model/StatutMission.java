package ma.emsi.ambugo.reservation.model;

/** Étapes d'une mission, dans l'ordre. L'ambulancier passe de l'une à la suivante (AMB-36). */
public enum StatutMission {
    CONFIRMEE,
    EN_ROUTE,
    PRIS_EN_CHARGE,
    ARRIVE,
    TERMINEE,
    ANNULEE;

    /** L'étape qui suit, ou null si la mission est finie (TERMINEE ou ANNULEE). */
    public StatutMission suivant() {
        return switch (this) {
            case CONFIRMEE -> EN_ROUTE;
            case EN_ROUTE -> PRIS_EN_CHARGE;
            case PRIS_EN_CHARGE -> ARRIVE;
            case ARRIVE -> TERMINEE;
            case TERMINEE, ANNULEE -> null;
        };
    }
}
