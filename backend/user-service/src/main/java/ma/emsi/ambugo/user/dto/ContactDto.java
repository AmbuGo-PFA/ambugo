package ma.emsi.ambugo.user.dto;

import ma.emsi.ambugo.user.model.Utilisateur;

/**
 * Coordonnées montrées à l'autre partie d'un transport :
 * le client voit son ambulancier, l'ambulancier voit son client.
 */
public record ContactDto(
        String keycloakId,
        String prenom,
        String nom,
        String telephone
) {
    public static ContactDto de(Utilisateur u) {
        return new ContactDto(u.getKeycloakId(), u.getPrenom(), u.getNom(), u.getTelephone());
    }
}
