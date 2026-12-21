package ma.emsi.ambugo.user.security;

import ma.emsi.ambugo.user.service.DossierAmbulancierService;
import ma.emsi.ambugo.user.service.UtilisateurService;
import ma.emsi.ambugo.user.web.UtilisateurController;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Vérifie que les erreurs 401 / 403 de Spring Security sont au format {"message": "..."}. */
@WebMvcTest(UtilisateurController.class)
@Import({SecurityConfig.class, ErreursSecurite.class})
class ErreursSecuriteTest {

    @Autowired
    private MockMvc mvc;

    /** Le contrôleur utilise aussi le service des dossiers ambulanciers (pièces justificatives). */
    @MockBean
    private DossierAmbulancierService dossiers;

    @MockBean
    private UtilisateurService service;

    /** Remplace Keycloak : décide si un token est valide et quels rôles il contient. */
    @MockBean
    private JwtDecoder jwtDecoder;

    private static Jwt jwtAvecRole(String role) {
        return Jwt.withTokenValue("token-" + role)
                .header("alg", "RS256")
                .subject("kc-123")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .claim("realm_access", Map.of("roles", List.of(role)))
                .build();
    }

    @Test
    @DisplayName("Sans token : 401 avec un message JSON")
    void sansToken() throws Exception {
        mvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.message").value("Authentification requise"))
                .andExpect(header().exists("WWW-Authenticate"));
    }

    @Test
    @DisplayName("Token invalide ou expiré : 401 avec un message JSON")
    void tokenInvalide() throws Exception {
        when(jwtDecoder.decode("token-expire")).thenThrow(new BadJwtException("Jwt expired"));

        mvc.perform(get("/api/users/me").header("Authorization", "Bearer token-expire"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Session invalide ou expirée, veuillez vous reconnecter"));
    }

    @Test
    @DisplayName("Client sur une route admin : 403 avec un message JSON")
    void clientSurRouteAdmin() throws Exception {
        when(jwtDecoder.decode("token-CLIENT")).thenReturn(jwtAvecRole("CLIENT"));

        mvc.perform(get("/api/users/admin/en-attente").header("Authorization", "Bearer token-CLIENT"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.message").value("Accès refusé : vous n'avez pas les droits nécessaires"));
    }

    @Test
    @DisplayName("Admin sur une route admin : 200")
    void adminSurRouteAdmin() throws Exception {
        when(jwtDecoder.decode("token-ADMIN")).thenReturn(jwtAvecRole("ADMIN"));
        when(service.enAttente()).thenReturn(List.of());

        mvc.perform(get("/api/users/admin/en-attente").header("Authorization", "Bearer token-ADMIN"))
                .andExpect(status().isOk());
    }
}
