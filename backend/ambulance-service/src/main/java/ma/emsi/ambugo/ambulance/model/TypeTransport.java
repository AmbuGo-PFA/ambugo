package ma.emsi.ambugo.ambulance.model;

/**
 * Type d'une ambulance, et type de transport d'une demande (mêmes valeurs que demande-service).
 * L'ordre compte : du moins équipé au plus équipé.
 */
public enum TypeTransport {
    ASSIS,
    ALLONGE,
    MEDICALISE;

    /**
     * Une ambulance peut faire un transport de son niveau ou d'un niveau inférieur :
     * MEDICALISE fait tout, ALLONGE fait ALLONGE et ASSIS, ASSIS ne fait que ASSIS.
     */
    public boolean peutTransporter(TypeTransport demande) {
        return this.ordinal() >= demande.ordinal();
    }
}
