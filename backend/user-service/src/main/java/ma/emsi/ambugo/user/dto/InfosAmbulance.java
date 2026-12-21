package ma.emsi.ambugo.user.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/**
 * Partie « ambulance » de l'inscription d'un ambulancier (envoyée avec les documents).
 * typeAmbulance : ASSIS, ALLONGE ou MEDICALISE.
 */
public record InfosAmbulance(
        @NotBlank(message = "L'immatriculation est obligatoire") String immatriculation,
        @NotBlank(message = "Le type d'ambulance est obligatoire") String typeAmbulance,
        @NotNull(message = "La date de fin de l'assurance est obligatoire")
        @Future(message = "L'assurance est déjà expirée") LocalDate dateExpirationAssurance
) {}
