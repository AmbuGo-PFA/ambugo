-- Une clinique privée par gestionnaire.
-- gestionnaire_id = identifiant Keycloak du gestionnaire (claim "sub" du token).
-- Les lits et les spécialités arrivent avec AMB-34 (migration V2).
CREATE TABLE clinique (
    id              BIGSERIAL PRIMARY KEY,
    gestionnaire_id VARCHAR(64)      NOT NULL UNIQUE,
    nom             VARCHAR(150)     NOT NULL,
    adresse         VARCHAR(255)     NOT NULL,
    lat             DOUBLE PRECISION NOT NULL,
    lng             DOUBLE PRECISION NOT NULL,
    telephone       VARCHAR(30),
    date_creation   TIMESTAMP        NOT NULL
);

-- La liste proposée au client est triée par nom
CREATE INDEX idx_clinique_nom ON clinique (nom);
