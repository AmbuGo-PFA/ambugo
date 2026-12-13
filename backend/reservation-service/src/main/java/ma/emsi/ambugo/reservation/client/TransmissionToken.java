package ma.emsi.ambugo.reservation.client;

import feign.RequestInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** Recopie l'en-tête "Authorization: Bearer ..." de la requête reçue dans les appels Feign. */
@Configuration
public class TransmissionToken {

    @Bean
    RequestInterceptor transmettreToken() {
        return modele -> {
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributs) {
                HttpServletRequest requete = attributs.getRequest();
                String token = requete.getHeader(HttpHeaders.AUTHORIZATION);
                if (token != null) {
                    modele.header(HttpHeaders.AUTHORIZATION, token);
                }
            }
        };
    }
}
