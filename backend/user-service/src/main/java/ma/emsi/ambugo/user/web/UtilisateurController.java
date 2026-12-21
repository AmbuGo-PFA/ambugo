package ma.emsi.ambugo.user.web;

import ma.emsi.ambugo.user.dto.DocumentDto;
import ma.emsi.ambugo.user.dto.InfosAmbulance;
import ma.emsi.ambugo.user.dto.RefusRequest;
import ma.emsi.ambugo.user.model.Role;
import ma.emsi.ambugo.user.model.TypeDocument;
import ma.emsi.ambugo.user.service.DossierAmbulancierService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Map;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import ma.emsi.ambugo.user.dto.InscriptionRequest;
import ma.emsi.ambugo.user.dto.ContactDto;
import ma.emsi.ambugo.user.dto.UtilisateurDto;
import ma.emsi.ambugo.user.service.UtilisateurService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Utilisateurs", description = "Inscription, profil et validation des comptes")
public class UtilisateurController {

    private final UtilisateurService service;
    private final DossierAmbulancierService dossiers;

    public UtilisateurController(UtilisateurService service, DossierAmbulancierService dossiers) {
        this.service = service;
        this.dossiers = dossiers;
    }

    @PostMapping(value = "/inscription", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer un compte client ou clinique (l'ambulancier envoie aussi ses pièces : voir multipart)")
    public UtilisateurDto inscription(@Valid @RequestBody InscriptionRequest req) {
        if (req.role() == Role.AMBULANCIER) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Un ambulancier doit joindre la photo de l'ambulance, la carte grise, le permis et l'assurance");
        }
        return service.inscrire(req);
    }

    @PostMapping(value = "/inscription", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Inscription d'un ambulancier avec son ambulance et ses pièces justificatives")
    public UtilisateurDto inscriptionAmbulancier(
            @Valid @RequestPart("donnees") InscriptionRequest req,
            @Valid @RequestPart("ambulance") InfosAmbulance ambulance,
            @RequestPart(value = "photoAmbulance", required = false) MultipartFile photoAmbulance,
            @RequestPart(value = "carteGrise", required = false) MultipartFile carteGrise,
            @RequestPart(value = "permis", required = false) MultipartFile permis,
            @RequestPart(value = "assurance", required = false) MultipartFile assurance,
            @RequestPart(value = "agrement", required = false) MultipartFile agrement) {
        Map<TypeDocument, MultipartFile> fichiers = new EnumMap<>(TypeDocument.class);
        if (photoAmbulance != null) fichiers.put(TypeDocument.PHOTO_AMBULANCE, photoAmbulance);
        if (carteGrise != null) fichiers.put(TypeDocument.CARTE_GRISE, carteGrise);
        if (permis != null) fichiers.put(TypeDocument.PERMIS, permis);
        if (assurance != null) fichiers.put(TypeDocument.ASSURANCE, assurance);
        if (agrement != null) fichiers.put(TypeDocument.AGREMENT, agrement);
        return dossiers.inscrire(req, ambulance, fichiers);
    }

    @GetMapping("/me")
    @Operation(summary = "Profil de l'utilisateur connecté")
    public UtilisateurDto moi(@AuthenticationPrincipal Jwt jwt) {
        return service.moi(jwt);
    }

    @GetMapping("/contacts")
    @Operation(summary = "Nom et téléphone de plusieurs utilisateurs (ids Keycloak séparés par des virgules, 50 max)")
    public List<ContactDto> contacts(@RequestParam List<String> ids) {
        return service.contacts(ids);
    }

    @GetMapping("/admin/en-attente")
    @Operation(summary = "Ambulanciers et cliniques en attente de validation (admin)")
    public List<UtilisateurDto> enAttente() {
        return service.enAttente();
    }

    @PutMapping("/admin/{id}/valider")
    @Operation(summary = "Valider un compte (admin)")
    public UtilisateurDto valider(@PathVariable Long id) {
        return service.valider(id);
    }

    @PutMapping("/admin/{id}/refuser")
    @Operation(summary = "Refuser un compte, avec un motif facultatif (admin)")
    public UtilisateurDto refuser(@PathVariable Long id, @Valid @RequestBody(required = false) RefusRequest refus) {
        return service.refuser(id, refus == null ? null : refus.motif());
    }

    @GetMapping("/admin/{id}/documents")
    @Operation(summary = "Pièces justificatives d'un ambulancier (admin)")
    public List<DocumentDto> documents(@PathVariable Long id) {
        return dossiers.documents(id);
    }

    @GetMapping("/admin/documents/{documentId}/fichier")
    @Operation(summary = "Contenu d'une pièce (image ou PDF), affiché dans le navigateur (admin)")
    public ResponseEntity<byte[]> fichier(@PathVariable Long documentId) {
        DossierAmbulancierService.Fichier f = dossiers.fichier(documentId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(f.typeContenu()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename(f.nom(), StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(f.contenu());
    }
}
