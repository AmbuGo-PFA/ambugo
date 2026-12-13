-- reservation-service : offres à prix libre, réservations, suivi des missions et avis.
-- Les identifiants d'utilisateurs sont les identifiants Keycloak (claim "sub" du token).
-- demande_id renvoie à demande-service : pas de clé étrangère entre deux services.

-- Prix proposé par un ambulancier pour une demande (une seule offre par ambulancier et par demande)
CREATE TABLE offre (
    id               BIGSERIAL PRIMARY KEY,
    demande_id       BIGINT         NOT NULL,
    ambulancier_id   VARCHAR(64)    NOT NULL,
    prix             NUMERIC(10, 2) NOT NULL CHECK (prix > 0),
    message          VARCHAR(255),
    statut           VARCHAR(20)    NOT NULL,
    date_expiration  TIMESTAMP      NOT NULL,
    date_creation    TIMESTAMP      NOT NULL,
    CONSTRAINT uk_offre_demande_ambulancier UNIQUE (demande_id, ambulancier_id)
);
CREATE INDEX idx_offre_demande ON offre (demande_id, statut);

-- Une seule réservation par demande (UNIQUE) + colonne version pour le verrou optimiste (@Version)
CREATE TABLE reservation (
    id               BIGSERIAL PRIMARY KEY,
    demande_id       BIGINT         NOT NULL UNIQUE,
    offre_id         BIGINT         NOT NULL UNIQUE REFERENCES offre (id),
    client_id        VARCHAR(64)    NOT NULL,
    ambulancier_id   VARCHAR(64)    NOT NULL,
    prix             NUMERIC(10, 2) NOT NULL,
    statut           VARCHAR(20)    NOT NULL,
    version          BIGINT         NOT NULL DEFAULT 0,
    date_creation    TIMESTAMP      NOT NULL
);
CREATE INDEX idx_reservation_client ON reservation (client_id);
CREATE INDEX idx_reservation_ambulancier ON reservation (ambulancier_id);

-- Chaque changement d'étape d'une mission, avec sa date
CREATE TABLE historique_statut (
    id               BIGSERIAL PRIMARY KEY,
    reservation_id   BIGINT         NOT NULL REFERENCES reservation (id),
    statut           VARCHAR(20)    NOT NULL,
    date             TIMESTAMP      NOT NULL
);
CREATE INDEX idx_historique_reservation ON historique_statut (reservation_id, date);

-- Note du client sur l'ambulancier, une seule fois par réservation
CREATE TABLE avis (
    id               BIGSERIAL PRIMARY KEY,
    reservation_id   BIGINT         NOT NULL UNIQUE REFERENCES reservation (id),
    client_id        VARCHAR(64)    NOT NULL,
    ambulancier_id   VARCHAR(64)    NOT NULL,
    note             SMALLINT       NOT NULL CHECK (note BETWEEN 1 AND 5),
    commentaire      VARCHAR(500),
    date             TIMESTAMP      NOT NULL
);
CREATE INDEX idx_avis_ambulancier ON avis (ambulancier_id);
