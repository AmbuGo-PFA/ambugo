package ma.emsi.ambugo.reservation.web;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import static org.assertj.core.api.Assertions.assertThat;

class OffreControllerTest {

    private static Jwt token(String prenom, String nom) {
        Jwt.Builder b = Jwt.withTokenValue("t").header("alg", "none").subject("kc-ambulancier-1");
        if (prenom != null) b.claim("given_name", prenom);
        if (nom != null) b.claim("family_name", nom);
        return b.build();
    }

    @Test
    @DisplayName("Nom affiché au client : prénom + initiale du nom")
    void nomCourt() {
        assertThat(OffreController.nomCourt(token("Youssef", "Benali"))).isEqualTo("Youssef B.");
        assertThat(OffreController.nomCourt(token("Youssef", null))).isEqualTo("Youssef");
        assertThat(OffreController.nomCourt(token(null, null))).isEqualTo("Ambulancier");
    }
}
