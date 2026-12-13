package ma.emsi.ambugo.reservation.web;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Bouton "Authorize" de Swagger : il ouvre la page de connexion Keycloak (client ambugo-frontend, PKCE)
 * et ajoute ensuite le token à chaque requête. Plus besoin de copier un token à la main.
 * L'adresse de Keycloak suit la variable KEYCLOAK_URL (local ou serveur Azure).
 */
@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI openApi(@Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String realm) {
        OAuthFlow connexion = new OAuthFlow()
                .authorizationUrl(realm + "/protocol/openid-connect/auth")
                .tokenUrl(realm + "/protocol/openid-connect/token")
                .scopes(new Scopes().addString("openid", "Connexion OpenID"));

        SecurityScheme keycloak = new SecurityScheme()
                .type(SecurityScheme.Type.OAUTH2)
                .flows(new OAuthFlows().authorizationCode(connexion));

        return new OpenAPI()
                .info(new Info().title("AmbuGo - reservation-service"))
                .components(new Components().addSecuritySchemes("keycloak", keycloak))
                .addSecurityItem(new SecurityRequirement().addList("keycloak"));
    }
}
