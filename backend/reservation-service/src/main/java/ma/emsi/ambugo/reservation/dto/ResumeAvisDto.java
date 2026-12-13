package ma.emsi.ambugo.reservation.dto;

/** Note moyenne d'un ambulancier (null s'il n'a encore aucun avis) et nombre d'avis. */
public record ResumeAvisDto(Double moyenne, long nombre) {}
