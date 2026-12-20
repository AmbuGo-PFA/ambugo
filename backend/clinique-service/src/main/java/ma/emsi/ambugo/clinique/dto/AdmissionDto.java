package ma.emsi.ambugo.clinique.dto;

import ma.emsi.ambugo.clinique.model.Admission;
import ma.emsi.ambugo.clinique.model.StatutAdmission;

import java.time.LocalDateTime;

/** Une demande d'admission, vue par la clinique ou par le client (AMB-37). */
public record AdmissionDto(
        Long id,
        Long demandeId,
        String nomClinique,
        String nomClient,
        String nomAmbulancier,
        String adresseDepart,
        String typeTransport,
        LocalDateTime dateSouhaitee,
        StatutAdmission statut,
        Long specialiteId,
        String specialite,
        String motifRefus,
        LocalDateTime dateReception,
        LocalDateTime dateReponse
) {
    public static AdmissionDto de(Admission a) {
        return new AdmissionDto(a.getId(), a.getDemandeId(),
                a.getClinique() != null ? a.getClinique().getNom() : null,
                a.getNomClient(), a.getNomAmbulancier(),
                a.getAdresseDepart(), a.getTypeTransport(), a.getDateSouhaitee(), a.getStatut(),
                a.getSpecialite() != null ? a.getSpecialite().getId() : null,
                a.getSpecialite() != null ? a.getSpecialite().getNom() : null,
                a.getMotifRefus(), a.getDateReception(), a.getDateReponse());
    }
}
