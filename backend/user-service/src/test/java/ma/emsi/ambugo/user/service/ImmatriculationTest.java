package ma.emsi.ambugo.user.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class ImmatriculationTest {

    @ParameterizedTest
    @DisplayName("Les plaques marocaines sont acceptées et écrites 12345-A-6")
    @CsvSource(delimiter = ';', value = {
            "12345-A-6;12345-A-6",
            " 12345 a 6 ;12345-A-6",
            "12345|B|26;12345-B-26",
            "00123-D-1;123-D-1",
            "12345-أ-6;12345-أ-6",
            "9 - ب - 89;9-ب-89"})
    void valides(String saisie, String attendu) {
        assertThat(Immatriculation.normaliser(saisie)).isEqualTo(attendu);
    }

    @ParameterizedTest
    @DisplayName("Un format qui n'est pas une plaque marocaine est refusé")
    @ValueSource(strings = {"", "ABC", "123456-A-6", "12345-AB-6", "12345-A-90", "12345-A-0", "12345A6", "12345-1-6"})
    void invalides(String saisie) {
        assertThat(Immatriculation.normaliser(saisie)).isNull();
    }
}
