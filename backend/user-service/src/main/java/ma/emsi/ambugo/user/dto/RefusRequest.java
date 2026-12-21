package ma.emsi.ambugo.user.dto;

import jakarta.validation.constraints.Size;

/** Motif donné par l'administrateur quand il refuse un compte (facultatif). */
public record RefusRequest(@Size(max = 255, message = "Motif trop long (255 caractères au plus)") String motif) {}
