package ma.emsi.ambugo.user.service;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Immatriculation marocaine : numéro (1 à 5 chiffres), une lettre (arabe ou son équivalent latin),
 * code de la préfecture (1 à 89). Exemples acceptés : « 12345-أ-6 », « 12345 A 6 », « 12345|B|26 ».
 * Le résultat est toujours écrit « 12345-A-6 ».
 */
public final class Immatriculation {

    private static final Pattern FORMAT = Pattern.compile(
            "^\\s*(\\d{1,5})\\s*[-|/ ]\\s*([A-Za-z]|[\\u0621-\\u064A]\\u0640?)\\s*[-|/ ]\\s*(\\d{1,2})\\s*$");

    private Immatriculation() {}

    /** Renvoie la forme normalisée, ou null si le format n'est pas celui d'une plaque marocaine. */
    public static String normaliser(String saisie) {
        if (saisie == null) return null;
        Matcher m = FORMAT.matcher(saisie);
        if (!m.matches()) return null;
        int region = Integer.parseInt(m.group(3));
        if (region < 1 || region > 89) return null;
        return Integer.parseInt(m.group(1)) + "-" + m.group(2).toUpperCase(Locale.ROOT) + "-" + region;
    }
}
