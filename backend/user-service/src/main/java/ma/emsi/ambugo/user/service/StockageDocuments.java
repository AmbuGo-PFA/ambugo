package ma.emsi.ambugo.user.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

/**
 * Range les pièces justificatives sur le disque : <dossier>/<utilisateur>/<uuid>.<ext>.
 * Seuls les JPEG, PNG, WebP et PDF de 5 Mo au plus sont acceptés, et on vérifie
 * les premiers octets du fichier (un .exe renommé en .pdf est refusé).
 */
@Component
public class StockageDocuments {

    public static final long TAILLE_MAX = 5L * 1024 * 1024;

    /** type de contenu -> extension */
    private static final Map<String, String> TYPES = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp",
            "application/pdf", "pdf");

    private final Path racine;

    public StockageDocuments(@Value("${ambugo.documents.dossier:documents}") String dossier) {
        this.racine = Path.of(dossier).toAbsolutePath().normalize();
    }

    /** Vérifie le fichier et renvoie son vrai type de contenu (d'après ses premiers octets). */
    public String verifier(MultipartFile fichier, String libelle) {
        if (fichier == null || fichier.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, libelle + " : fichier manquant");
        }
        if (fichier.getSize() > TAILLE_MAX) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, libelle + " : 5 Mo au plus");
        }
        String type;
        try (InputStream in = fichier.getInputStream()) {
            type = typeReel(in.readNBytes(12));
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, libelle + " : fichier illisible");
        }
        if (type == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, libelle + " : photo (JPEG, PNG, WebP) ou PDF seulement");
        }
        return type;
    }

    /** Enregistre le fichier et renvoie son chemin relatif. */
    public String enregistrer(Long utilisateurId, MultipartFile fichier, String typeContenu) {
        String relatif = utilisateurId + "/" + UUID.randomUUID() + "." + TYPES.get(typeContenu);
        Path cible = racine.resolve(relatif).normalize();
        try {
            Files.createDirectories(cible.getParent());
            try (InputStream in = fichier.getInputStream()) {
                Files.copy(in, cible);
            }
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Impossible d'enregistrer le document", e);
        }
        return relatif;
    }

    public byte[] lire(String relatif) {
        Path chemin = racine.resolve(relatif).normalize();
        if (!chemin.startsWith(racine)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Document introuvable");
        }
        try {
            return Files.readAllBytes(chemin);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Fichier du document introuvable");
        }
    }

    /** Supprime les fichiers d'un utilisateur (inscription annulée). Les erreurs sont ignorées. */
    public void supprimerTout(Long utilisateurId) {
        Path dossier = racine.resolve(String.valueOf(utilisateurId)).normalize();
        if (!dossier.startsWith(racine) || !Files.isDirectory(dossier)) return;
        try (var fichiers = Files.list(dossier)) {
            fichiers.forEach(f -> { try { Files.deleteIfExists(f); } catch (IOException ignore) { } });
            Files.deleteIfExists(dossier);
        } catch (IOException ignore) {
            // rien de grave : un dossier vide reste sur le disque
        }
    }

    /** Reconnaît JPEG, PNG, WebP et PDF par leurs premiers octets. */
    static String typeReel(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) return "image/jpeg";
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') return "image/png";
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') return "image/webp";
        if (b.length >= 5 && b[0] == '%' && b[1] == 'P' && b[2] == 'D' && b[3] == 'F' && b[4] == '-') return "application/pdf";
        return null;
    }
}
