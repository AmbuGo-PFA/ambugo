package ma.emsi.ambugo.user.dto;

import ma.emsi.ambugo.user.model.Role;
import ma.emsi.ambugo.user.model.StatutCompte;
import ma.emsi.ambugo.user.model.Utilisateur;

import java.time.LocalDateTime;

public record UtilisateurDto(
        Long id,
        String nom,
        String prenom,
        String email,
        String telephone,
        Role role,
        StatutCompte statut,
        String matricule,
        LocalDateTime dateCreation,
        String immatriculation,
        String typeAmbulance,
        String motifRefus
) {
    public static UtilisateurDto de(Utilisateur u) {
        return new UtilisateurDto(u.getId(), u.getNom(), u.getPrenom(), u.getEmail(), u.getTelephone(),
                u.getRole(), u.getStatut(), u.getMatricule(), u.getDateCreation(),
                u.getImmatriculation(), u.getTypeAmbulance(), u.getMotifRefus());
    }
}
