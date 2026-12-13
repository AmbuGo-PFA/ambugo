package ma.emsi.ambugo.reservation.dto;

import ma.emsi.ambugo.reservation.model.Avis;

import java.time.LocalDateTime;

public record AvisDto(Long reservationId, int note, String commentaire, LocalDateTime date) {

    public static AvisDto de(Avis a) {
        return new AvisDto(a.getReservationId(), a.getNote(), a.getCommentaire(), a.getDate());
    }
}
