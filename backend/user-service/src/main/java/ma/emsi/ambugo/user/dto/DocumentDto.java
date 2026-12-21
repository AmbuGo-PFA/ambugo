package ma.emsi.ambugo.user.dto;

import ma.emsi.ambugo.user.model.Document;
import ma.emsi.ambugo.user.model.TypeDocument;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Description d'une pièce pour l'administrateur (le fichier lui-même se télécharge à part). */
public record DocumentDto(
        Long id,
        TypeDocument type,
        String libelle,
        String nomFichier,
        String typeContenu,
        long taille,
        LocalDate dateExpiration,
        boolean expire,
        LocalDateTime dateDepot
) {
    public static DocumentDto de(Document d) {
        boolean expire = d.getDateExpiration() != null && d.getDateExpiration().isBefore(LocalDate.now());
        return new DocumentDto(d.getId(), d.getType(), d.getType().getLibelle(), d.getNomFichier(),
                d.getTypeContenu(), d.getTaille(), d.getDateExpiration(), expire, d.getDateDepot());
    }
}
