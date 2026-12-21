package ma.emsi.ambugo.ambulance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import ma.emsi.ambugo.ambulance.model.TypeTransport;

/**
 * Corps de POST /api/ambulances/moi. Pas d'ambulancierId : il est pris dans le token.
 * Immatriculation marocaine, ex. "12345-A-6" (chiffres, lettres latines ou arabes, tirets, espaces).
 */
public record EnregistrementAmbulanceRequest(
        @NotBlank(message = "L'immatriculation est obligatoire")
        // plaque marocaine : numéro (1 à 5 chiffres), lettre (arabe ou latine), région (1 à 2 chiffres)
        @Pattern(regexp = "^\\s*\\d{1,5}\\s*[-|/ ]\\s*([A-Za-z]|[\\u0621-\\u064A]\\u0640?)\\s*[-|/ ]\\s*\\d{1,2}\\s*$",
                 message = "Immatriculation invalide : numéro, lettre, région (ex. 12345-A-6 ou 12345-أ-6)") String immatriculation,

        @NotNull(message = "Le type d'ambulance est obligatoire") TypeTransport type
) {}
