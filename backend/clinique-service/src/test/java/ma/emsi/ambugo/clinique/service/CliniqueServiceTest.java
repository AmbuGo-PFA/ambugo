package ma.emsi.ambugo.clinique.service;

import ma.emsi.ambugo.clinique.dto.CliniqueDto;
import ma.emsi.ambugo.clinique.dto.FicheCliniqueRequest;
import ma.emsi.ambugo.clinique.model.Clinique;
import ma.emsi.ambugo.clinique.repository.CliniqueRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CliniqueServiceTest {

    private static final String GESTIONNAIRE = "kc-gestionnaire-1";

    @Mock
    private CliniqueRepository repo;

    @InjectMocks
    private CliniqueService service;

    private static FicheCliniqueRequest fiche(String telephone) {
        return new FicheCliniqueRequest("  Clinique Al Amal ", " Bd Anfa, Casablanca ",
                33.5731, -7.5898, telephone);
    }

    private static Clinique clinique(Long id, String nom) {
        Clinique c = new Clinique();
        c.setId(id);
        c.setGestionnaireId(GESTIONNAIRE);
        c.setNom(nom);
        c.setAdresse("Adresse");
        c.setLat(33.0);
        c.setLng(-7.0);
        return c;
    }

    private static HttpStatusCode statutDe(Throwable e) {
        return ((ResponseStatusException) e).getStatusCode();
    }

    @Test
    @DisplayName("Création : gestionnaire pris dans le token, champs nettoyés")
    void creation() {
        when(repo.existsByGestionnaireId(GESTIONNAIRE)).thenReturn(false);
        when(repo.saveAndFlush(any(Clinique.class))).thenAnswer(inv -> {
            Clinique c = inv.getArgument(0);
            c.setId(3L);
            return c;
        });

        CliniqueDto dto = service.creer(fiche(" 0522000000 "), GESTIONNAIRE);

        assertThat(dto.id()).isEqualTo(3L);
        assertThat(dto.nom()).isEqualTo("Clinique Al Amal");
        assertThat(dto.adresse()).isEqualTo("Bd Anfa, Casablanca");
        assertThat(dto.telephone()).isEqualTo("0522000000");

        ArgumentCaptor<Clinique> enregistree = ArgumentCaptor.forClass(Clinique.class);
        verify(repo).saveAndFlush(enregistree.capture());
        assertThat(enregistree.getValue().getGestionnaireId()).isEqualTo(GESTIONNAIRE);
    }

    @Test
    @DisplayName("Création : un téléphone vide est enregistré comme null")
    void telephoneVide() {
        when(repo.existsByGestionnaireId(GESTIONNAIRE)).thenReturn(false);
        when(repo.saveAndFlush(any(Clinique.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThat(service.creer(fiche("   "), GESTIONNAIRE).telephone()).isNull();
    }

    @Test
    @DisplayName("Création : refusée (409) si le gestionnaire a déjà une clinique")
    void dejaUneClinique() {
        when(repo.existsByGestionnaireId(GESTIONNAIRE)).thenReturn(true);

        assertThatThrownBy(() -> service.creer(fiche(null), GESTIONNAIRE))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.CONFLICT));
        verify(repo, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Création : deux créations simultanées, la contrainte UNIQUE donne 409")
    void creationSimultanee() {
        when(repo.existsByGestionnaireId(GESTIONNAIRE)).thenReturn(false);
        when(repo.saveAndFlush(any(Clinique.class))).thenThrow(new DataIntegrityViolationException("unique"));

        assertThatThrownBy(() -> service.creer(fiche(null), GESTIONNAIRE))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    @DisplayName("Ma clinique : 404 si le gestionnaire ne l'a pas encore créée")
    void maCliniqueAbsente() {
        when(repo.findByGestionnaireId(GESTIONNAIRE)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.maClinique(GESTIONNAIRE))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    @DisplayName("Modification : la fiche du gestionnaire est mise à jour")
    void modification() {
        Clinique c = clinique(3L, "Ancien nom");
        when(repo.findByGestionnaireId(GESTIONNAIRE)).thenReturn(Optional.of(c));

        CliniqueDto dto = service.modifier(fiche(null), GESTIONNAIRE);

        assertThat(dto.nom()).isEqualTo("Clinique Al Amal");
        assertThat(c.getLat()).isEqualTo(33.5731);
    }

    @Test
    @DisplayName("Liste : toutes les cliniques, dans l'ordre donné par le repository (alphabétique)")
    void liste() {
        when(repo.findAllByOrderByNomAsc()).thenReturn(List.of(clinique(2L, "Atlas"), clinique(1L, "Zerktouni")));

        assertThat(service.lister()).extracting(CliniqueDto::nom).containsExactly("Atlas", "Zerktouni");
    }

    @Test
    @DisplayName("Détail : clinique inexistante → 404")
    void detailIntrouvable() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.consulter(99L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.NOT_FOUND));
    }
}
