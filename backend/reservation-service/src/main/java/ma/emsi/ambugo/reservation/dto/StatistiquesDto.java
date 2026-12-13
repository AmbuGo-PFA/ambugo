package ma.emsi.ambugo.reservation.dto;

import ma.emsi.ambugo.reservation.model.StatutMission;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Chiffres pour l'écran de supervision admin (AMB-44).
 * tauxReservation = part des demandes reçues qui ont abouti à une réservation, en %.
 * prixMoyen, tauxReservation et noteMoyenne sont null tant qu'il n'y a rien à calculer.
 */
public record StatistiquesDto(
        long demandesRecues,
        long offresProposees,
        long reservations,
        Map<StatutMission, Long> reservationsParStatut,
        long missionsTerminees,
        BigDecimal prixMoyen,
        BigDecimal montantMissionsTerminees,
        Double tauxReservation,
        Double noteMoyenne,
        long nombreAvis
) {}
