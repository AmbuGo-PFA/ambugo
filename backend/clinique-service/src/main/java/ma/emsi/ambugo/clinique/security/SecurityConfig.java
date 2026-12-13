package ma.emsi.ambugo.clinique.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Repris de user-service ; seules les règles d'accès changent. */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, ErreursSecurite erreurs) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/actuator/health").permitAll()
                // la fiche de SA clinique : réservé au gestionnaire
                .requestMatchers("/api/cliniques/ma-clinique/**").hasRole("GESTIONNAIRE_CLINIQUE")
                // AMB-37 : le client consulte la réponse de la clinique à sa demande
                .requestMatchers("/api/cliniques/admissions/**").hasRole("CLIENT")
                // la liste et le détail : tout utilisateur connecté (le client choisit sa destination)
                .anyRequest().authenticated())
            // 401 et 403 au format {"message": "..."}, comme les autres erreurs
            .exceptionHandling(ex -> ex.authenticationEntryPoint(erreurs).accessDeniedHandler(erreurs))
            .oauth2ResourceServer(oauth -> oauth
                .jwt(jwt -> jwt.jwtAuthenticationConverter(convertisseur()))
                .authenticationEntryPoint(erreurs)
                .accessDeniedHandler(erreurs));
        return http.build();
    }

    /** Transforme les rôles Keycloak (claim realm_access.roles) en ROLE_CLIENT, ROLE_ADMIN, ... */
    private JwtAuthenticationConverter convertisseur() {
        JwtAuthenticationConverter convertisseur = new JwtAuthenticationConverter();
        convertisseur.setJwtGrantedAuthoritiesConverter(SecurityConfig::rolesKeycloak);
        return convertisseur;
    }

    static Collection<GrantedAuthority> rolesKeycloak(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess == null || !(realmAccess.get("roles") instanceof Collection<?> roles)) {
            return List.of();
        }
        return roles.stream()
                .map(r -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r))
                .toList();
    }
}
