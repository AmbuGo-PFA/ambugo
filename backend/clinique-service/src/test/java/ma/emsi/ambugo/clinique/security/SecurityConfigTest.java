package ma.emsi.ambugo.clinique.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityConfigTest {

    private static Jwt token(Map<String, Object> claims) {
        Jwt.Builder builder = Jwt.withTokenValue("t").header("alg", "none").subject("kc-gestionnaire-1");
        claims.forEach(builder::claim);
        return builder.build();
    }

    @Test
    @DisplayName("Les rôles Keycloak (realm_access.roles) deviennent ROLE_...")
    void rolesKeycloak() {
        Jwt jwt = token(Map.of("realm_access", Map.of("roles", List.of("GESTIONNAIRE_CLINIQUE", "offline_access"))));

        assertThat(SecurityConfig.rolesKeycloak(jwt))
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_GESTIONNAIRE_CLINIQUE", "ROLE_offline_access");
    }

    @Test
    @DisplayName("Token sans realm_access : aucun rôle")
    void sansRoles() {
        Jwt jwt = token(Map.of("email", "clinique@ambugo.ma"));

        assertThat(SecurityConfig.rolesKeycloak(jwt)).isEmpty();
    }
}
