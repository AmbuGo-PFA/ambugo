package ma.emsi.ambugo.reservation.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Les erreurs 401 et 403 sont produites par Spring Security, avant d'arriver aux contrôleurs :
 * GlobalExceptionHandler ne les voit donc pas. Cette classe les renvoie au même format {"message": "..."}.
 * Les gestionnaires standard sont appelés d'abord pour garder l'en-tête WWW-Authenticate (norme OAuth2).
 */
@Component
public class ErreursSecurite implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper json;
    private final BearerTokenAuthenticationEntryPoint entreeStandard = new BearerTokenAuthenticationEntryPoint();
    private final BearerTokenAccessDeniedHandler refusStandard = new BearerTokenAccessDeniedHandler();

    public ErreursSecurite(ObjectMapper json) {
        this.json = json;
    }

    /** 401 : pas de token, ou token invalide / expiré. */
    @Override
    public void commence(HttpServletRequest req, HttpServletResponse rep, AuthenticationException e) throws IOException {
        entreeStandard.commence(req, rep, e);
        String message = e instanceof InvalidBearerTokenException
                ? "Session invalide ou expirée, veuillez vous reconnecter"
                : "Authentification requise";
        ecrire(rep, HttpStatus.UNAUTHORIZED, message);
    }

    /** 403 : connecté, mais sans le rôle nécessaire. */
    @Override
    public void handle(HttpServletRequest req, HttpServletResponse rep, AccessDeniedException e) throws IOException {
        refusStandard.handle(req, rep, e);
        ecrire(rep, HttpStatus.FORBIDDEN, "Accès refusé : vous n'avez pas les droits nécessaires");
    }

    private void ecrire(HttpServletResponse rep, HttpStatus statut, String message) throws IOException {
        rep.setStatus(statut.value());
        rep.setContentType(MediaType.APPLICATION_JSON_VALUE);
        rep.setCharacterEncoding(StandardCharsets.UTF_8.name());
        json.writeValue(rep.getOutputStream(), Map.of("message", message));
    }
}
