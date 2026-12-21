-- Inscription de l'ambulancier avec son ambulance et ses pièces justificatives,
-- vérifiées par l'administrateur avant l'activation du compte.
ALTER TABLE utilisateur ADD COLUMN immatriculation VARCHAR(20);
ALTER TABLE utilisateur ADD COLUMN type_ambulance VARCHAR(20);
ALTER TABLE utilisateur ADD COLUMN motif_refus VARCHAR(255);

CREATE TABLE document (
    id               BIGSERIAL PRIMARY KEY,
    utilisateur_id   BIGINT       NOT NULL REFERENCES utilisateur (id) ON DELETE CASCADE,
    type             VARCHAR(30)  NOT NULL,
    nom_fichier      VARCHAR(255) NOT NULL,
    type_contenu     VARCHAR(60)  NOT NULL,
    taille           BIGINT       NOT NULL,
    chemin           VARCHAR(255) NOT NULL,
    date_expiration  DATE,
    date_depot       TIMESTAMP    NOT NULL
);

CREATE INDEX idx_document_utilisateur ON document (utilisateur_id);
-- une plaque ne peut appartenir qu'à un seul ambulancier (sauf compte refusé, qui peut se réinscrire)
CREATE UNIQUE INDEX uq_utilisateur_immatriculation ON utilisateur (immatriculation)
    WHERE immatriculation IS NOT NULL AND statut <> 'REFUSE';
