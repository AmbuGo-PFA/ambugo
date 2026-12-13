-- AMB-37 : demandes d'admission reçues par une clinique.
-- Une ligne par demande de transport dont la destination est une clinique AmbuGo.
-- Elle est créée à la réception de demande.creee (EN_ATTENTE_RESERVATION, invisible pour la clinique),
-- puis passe EN_ATTENTE quand le client a réservé un ambulancier (reservation.confirmee).
-- Si reservation.confirmee arrive avant demande.creee, la ligne est créée sans clinique
-- (EN_ATTENTE_DEMANDE) et complétée ensuite.
CREATE TABLE admission (
    id              BIGSERIAL PRIMARY KEY,
    demande_id      BIGINT      NOT NULL UNIQUE,
    clinique_id     BIGINT      REFERENCES clinique (id) ON DELETE CASCADE,
    client_id       VARCHAR(64),
    adresse_depart  VARCHAR(255),
    type_transport  VARCHAR(20),
    date_souhaitee  TIMESTAMP,
    reservation_id  BIGINT,
    statut          VARCHAR(30) NOT NULL,
    specialite_id   BIGINT      REFERENCES specialite (id) ON DELETE SET NULL,
    motif_refus     VARCHAR(255),
    date_reception  TIMESTAMP   NOT NULL,
    date_reponse    TIMESTAMP
);

CREATE INDEX idx_admission_clinique ON admission (clinique_id, statut);
