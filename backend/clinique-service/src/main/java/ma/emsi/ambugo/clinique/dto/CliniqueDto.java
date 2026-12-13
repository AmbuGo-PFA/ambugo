package ma.emsi.ambugo.clinique.dto;

import ma.emsi.ambugo.clinique.model.Clinique;

import java.util.List;

/**
 * Fiche publique d'une clinique (sans l'identifiant Keycloak du gestionnaire).
 * litsLibres = somme des lits libres de toutes ses spécialités (AMB-34).
 */
public record CliniqueDto(
        Long id,
        String nom,
        String adresse,
        Double lat,
        Double lng,
        String telephone,
        int litsLibres,
        List<SpecialiteDto> specialites
) {
    public static CliniqueDto de(Clinique c) {
        List<SpecialiteDto> specialites = c.getSpecialites().stream()
                .map(SpecialiteDto::de)
                .toList();
        int litsLibres = specialites.stream().mapToInt(SpecialiteDto::litsLibres).sum();
        return new CliniqueDto(c.getId(), c.getNom(), c.getAdresse(), c.getLat(), c.getLng(),
                c.getTelephone(), litsLibres, specialites);
    }
}
