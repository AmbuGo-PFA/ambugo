package ma.emsi.ambugo.clinique.dto;

import ma.emsi.ambugo.clinique.model.Specialite;

public record SpecialiteDto(
        Long id,
        String nom,
        Integer litsTotal,
        Integer litsLibres
) {
    public static SpecialiteDto de(Specialite s) {
        return new SpecialiteDto(s.getId(), s.getNom(), s.getLitsTotal(), s.getLitsLibres());
    }
}
