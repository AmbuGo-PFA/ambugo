-- AMB-29 : copie locale des demandes, reçue par Kafka (demande.creee).
-- Elle sert à savoir à quel client appartient une demande, sans appeler demande-service.
CREATE TABLE demande (
    id               BIGINT       PRIMARY KEY,
    client_id        VARCHAR(64)  NOT NULL,
    type_transport   VARCHAR(20),
    date_souhaitee   TIMESTAMP,
    date_reception   TIMESTAMP    NOT NULL
);
CREATE INDEX idx_demande_client ON demande (client_id);
