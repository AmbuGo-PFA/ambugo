package ma.emsi.ambugo.clinique.dto;

import ma.emsi.ambugo.clinique.model.Clinique;

/** Fiche publique d'une clinique (sans l'identifiant Keycloak du gestionnaire). */
public record CliniqueDto(
        Long id,
        String nom,
        String adresse,
        Double lat,
        Double lng,
        String telephone
) {
    public static CliniqueDto de(Clinique c) {
        return new CliniqueDto(c.getId(), c.getNom(), c.getAdresse(), c.getLat(), c.getLng(), c.getTelephone());
    }
}
