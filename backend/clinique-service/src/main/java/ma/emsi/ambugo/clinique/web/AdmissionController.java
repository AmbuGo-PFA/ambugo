package ma.emsi.ambugo.clinique.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import ma.emsi.ambugo.clinique.dto.AccepterAdmissionRequest;
import ma.emsi.ambugo.clinique.dto.AdmissionDto;
import ma.emsi.ambugo.clinique.dto.RefuserAdmissionRequest;
import ma.emsi.ambugo.clinique.service.AdmissionService;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * AMB-37 : /api/cliniques/ma-clinique/admissions est réservé au gestionnaire,
 * /api/cliniques/admissions/** au client (voir SecurityConfig).
 */
@RestController
@Tag(name = "Admissions", description = "La clinique répond aux demandes d'admission (AMB-37)")
public class AdmissionController {

    private final AdmissionService service;

    public AdmissionController(AdmissionService service) {
        this.service = service;
    }

    @GetMapping("/api/cliniques/ma-clinique/admissions")
    @Operation(summary = "Les demandes d'admission de ma clinique (les plus récentes en premier)")
    public List<AdmissionDto> lister(JwtAuthenticationToken auth) {
        return service.lister(auth.getName());
    }

    @PutMapping("/api/cliniques/ma-clinique/admissions/{id}/accepter")
    @Operation(summary = "Accepter : un lit libre en moins dans le service choisi (409 s'il n'y en a plus)")
    public AdmissionDto accepter(@PathVariable Long id, @Valid @RequestBody AccepterAdmissionRequest req,
                                 JwtAuthenticationToken auth) {
        return service.accepter(id, req.specialiteId(), auth.getName());
    }

    @PutMapping("/api/cliniques/ma-clinique/admissions/{id}/refuser")
    @Operation(summary = "Refuser, avec un motif facultatif")
    public AdmissionDto refuser(@PathVariable Long id, @Valid @RequestBody RefuserAdmissionRequest req,
                                JwtAuthenticationToken auth) {
        return service.refuser(id, req.motif(), auth.getName());
    }

    @GetMapping("/api/cliniques/admissions/demande/{demandeId}")
    @Operation(summary = "Client : la réponse de la clinique pour ma demande (404 s'il n'y en a pas encore)")
    public AdmissionDto pourDemande(@PathVariable Long demandeId, JwtAuthenticationToken auth) {
        return service.pourDemande(demandeId, auth.getName());
    }
}
