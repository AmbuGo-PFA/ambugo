package ma.emsi.ambugo.user.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StockageDocumentsTest {

    private static final byte[] PDF = "%PDF-1.7 contenu".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10};

    @Test
    @DisplayName("Le type est reconnu par les premiers octets, pas par le nom du fichier")
    void typeReel() {
        assertThat(StockageDocuments.typeReel(PDF)).isEqualTo("application/pdf");
        assertThat(StockageDocuments.typeReel(JPEG)).isEqualTo("image/jpeg");
        assertThat(StockageDocuments.typeReel("MZ exécutable".getBytes(StandardCharsets.UTF_8))).isNull();
    }

    @Test
    @DisplayName("Un faux PDF (exécutable renommé) est refusé")
    void fauxPdfRefuse(@TempDir Path dossier) {
        StockageDocuments stockage = new StockageDocuments(dossier.toString());
        MockMultipartFile faux = new MockMultipartFile("permis", "permis.pdf", "application/pdf", "MZ...".getBytes());
        assertThatThrownBy(() -> stockage.verifier(faux, "Permis"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("PDF");
    }

    @Test
    @DisplayName("Un fichier enregistré se relit à l'identique, rangé dans le dossier de l'utilisateur")
    void enregistrerPuisLire(@TempDir Path dossier) {
        StockageDocuments stockage = new StockageDocuments(dossier.toString());
        MockMultipartFile f = new MockMultipartFile("carteGrise", "carte grise.pdf", "application/pdf", PDF);
        String type = stockage.verifier(f, "Carte grise");
        String chemin = stockage.enregistrer(7L, f, type);

        assertThat(chemin).startsWith("7/").endsWith(".pdf");
        assertThat(stockage.lire(chemin)).isEqualTo(PDF);
    }

    @Test
    @DisplayName("Impossible de lire un fichier en dehors du dossier des documents")
    void cheminHorsDossier(@TempDir Path dossier) {
        StockageDocuments stockage = new StockageDocuments(dossier.resolve("docs").toString());
        assertThatThrownBy(() -> stockage.lire("../secret.txt")).isInstanceOf(ResponseStatusException.class);
    }
}
