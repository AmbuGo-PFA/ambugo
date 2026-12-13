package ma.emsi.ambugo.clinique.service;

import ma.emsi.ambugo.clinique.dto.CliniqueDto;
import ma.emsi.ambugo.clinique.dto.SpecialiteDto;
import ma.emsi.ambugo.clinique.dto.SpecialiteRequest;
import ma.emsi.ambugo.clinique.model.Clinique;
import ma.emsi.ambugo.clinique.model.Specialite;
import ma.emsi.ambugo.clinique.repository.CliniqueRepository;
import ma.emsi.ambugo.clinique.repository.SpecialiteRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SpecialiteServiceTest {

    private static final String GESTIONNAIRE = "kc-gestionnaire-1";

    @Mock
    private SpecialiteRepository repo;

    @Mock
    private CliniqueRepository cliniques;

    @InjectMocks
    private SpecialiteService service;

    private static Clinique clinique() {
        Clinique c = new Clinique();
        c.setId(7L);
        c.setGestionnaireId(GESTIONNAIRE);
        c.setNom("Clinique B");
        c.setAdresse("Maârif");
        c.setLat(33.58);
        c.setLng(-7.63);
        return c;
    }

    private static Specialite specialite(Long id, Clinique c, String nom, int total, int libres) {
        Specialite s = new Specialite();
        s.setId(id);
        s.setClinique(c);
        s.setNom(nom);
        s.setLitsTotal(total);
        s.setLitsLibres(libres);
        return s;
    }

    private static HttpStatusCode statutDe(Throwable e) {
        return ((ResponseStatusException) e).getStatusCode();
    }

    @Test
    @DisplayName("Ajout : la spécialité est rattachée à la clinique du token, nom nettoyé")
    void ajout() {
        Clinique c = clinique();
        when(cliniques.findByGestionnaireId(GESTIONNAIRE)).thenReturn(Optional.of(c));
        when(repo.existsByCliniqueIdAndNomIgnoreCase(7L, "Cardiologie")).thenReturn(false);
        when(repo.saveAndFlush(any(Specialite.class))).thenAnswer(inv -> {
            Specialite s = inv.getArgument(0);
            s.setId(1L);
            return s;
        });

        SpecialiteDto dto = service.ajouter(new SpecialiteRequest("  Cardiologie ", 12, 2), GESTIONNAIRE);

        ArgumentCaptor<Specialite> capture = ArgumentCaptor.forClass(Specialite.class);
        verify(repo).saveAndFlush(capture.capture());
        assertThat(capture.getValue().getClinique()).isSameAs(c);
        assertThat(dto).isEqualTo(new SpecialiteDto(1L, "Cardiologie", 12, 2));
    }

    @Test
    @DisplayName("Ajout : plus de lits libres que de lits au total -> 400")
    void ajoutLitsIncoherents() {
        when(cliniques.findByGestionnaireId(GESTIONNAIRE)).thenReturn(Optional.of(clinique()));

        assertThatThrownBy(() -> service.ajouter(new SpecialiteRequest("Cardiologie", 3, 5), GESTIONNAIRE))
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.BAD_REQUEST));
        verify(repo, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Ajout : spécialité déjà présente (même nom, casse différente) -> 409")
    void ajoutDoublon() {
        when(cliniques.findByGestionnaireId(GESTIONNAIRE)).thenReturn(Optional.of(clinique()));
        when(repo.existsByCliniqueIdAndNomIgnoreCase(7L, "cardiologie")).thenReturn(true);

        assertThatThrownBy(() -> service.ajouter(new SpecialiteRequest("cardiologie", 10, 1), GESTIONNAIRE))
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.CONFLICT));
        verify(repo, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Sans fiche clinique, le gestionnaire reçoit 404")
    void sansClinique() {
        when(cliniques.findByGestionnaireId(GESTIONNAIRE)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.lister(GESTIONNAIRE))
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    @DisplayName("Modifier la spécialité d'une autre clinique -> 404")
    void modifierAutreClinique() {
        when(cliniques.findByGestionnaireId(GESTIONNAIRE)).thenReturn(Optional.of(clinique()));
        when(repo.findByIdAndCliniqueId(99L, 7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.modifier(99L, new SpecialiteRequest("Pneumologie", 5, 1), GESTIONNAIRE))
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    @DisplayName("Boutons - et + : seul le nombre de lits libres change")
    void changerLitsLibres() {
        Clinique c = clinique();
        Specialite s = specialite(1L, c, "Traumatologie", 10, 3);
        when(cliniques.findByGestionnaireId(GESTIONNAIRE)).thenReturn(Optional.of(c));
        when(repo.findByIdAndCliniqueId(1L, 7L)).thenReturn(Optional.of(s));

        SpecialiteDto dto = service.changerLitsLibres(1L, 4, GESTIONNAIRE);

        assertThat(dto.litsLibres()).isEqualTo(4);
        assertThat(dto.litsTotal()).isEqualTo(10);
    }

    @Test
    @DisplayName("Boutons - et + : impossible de dépasser le total -> 400")
    void changerLitsLibresTropGrand() {
        Clinique c = clinique();
        when(cliniques.findByGestionnaireId(GESTIONNAIRE)).thenReturn(Optional.of(c));
        when(repo.findByIdAndCliniqueId(1L, 7L)).thenReturn(Optional.of(specialite(1L, c, "Traumatologie", 10, 10)));

        assertThatThrownBy(() -> service.changerLitsLibres(1L, 11, GESTIONNAIRE))
                .satisfies(e -> assertThat(statutDe(e)).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    @DisplayName("Suppression d'une spécialité de ma clinique")
    void suppression() {
        Clinique c = clinique();
        Specialite s = specialite(1L, c, "Cardiologie", 12, 2);
        when(cliniques.findByGestionnaireId(GESTIONNAIRE)).thenReturn(Optional.of(c));
        when(repo.findByIdAndCliniqueId(1L, 7L)).thenReturn(Optional.of(s));

        service.supprimer(1L, GESTIONNAIRE);

        verify(repo).delete(s);
    }

    @Test
    @DisplayName("La fiche publique additionne les lits libres de toutes les spécialités")
    void totalLitsLibres() {
        Clinique c = clinique();
        c.getSpecialites().add(specialite(1L, c, "Cardiologie", 12, 2));
        c.getSpecialites().add(specialite(2L, c, "Traumatologie", 10, 3));

        CliniqueDto dto = CliniqueDto.de(c);

        assertThat(dto.litsLibres()).isEqualTo(5);
        assertThat(dto.specialites()).extracting(SpecialiteDto::nom).containsExactly("Cardiologie", "Traumatologie");
    }
}
