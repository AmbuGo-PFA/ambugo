package ma.emsi.ambugo.user.model;

/** Pièces que l'ambulancier envoie à l'inscription. L'administrateur les vérifie avant d'activer le compte. */
public enum TypeDocument {
    PHOTO_AMBULANCE("Photo de l'ambulance", true),
    CARTE_GRISE("Carte grise", true),
    PERMIS("Permis de conduire", true),
    ASSURANCE("Attestation d'assurance", true),
    AGREMENT("Agrément du ministère de la Santé", false);

    private final String libelle;
    private final boolean obligatoire;

    TypeDocument(String libelle, boolean obligatoire) {
        this.libelle = libelle;
        this.obligatoire = obligatoire;
    }

    public String getLibelle() { return libelle; }
    public boolean isObligatoire() { return obligatoire; }
}
