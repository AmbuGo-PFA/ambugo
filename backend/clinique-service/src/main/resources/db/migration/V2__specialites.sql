-- AMB-34 : les spécialités d'une clinique, avec leurs lits.
-- Le client voit les lits libres quand il choisit sa clinique de destination.
CREATE TABLE specialite (
    id          BIGSERIAL PRIMARY KEY,
    clinique_id BIGINT       NOT NULL REFERENCES clinique (id) ON DELETE CASCADE,
    nom         VARCHAR(100) NOT NULL,
    lits_total  INTEGER      NOT NULL CHECK (lits_total >= 0),
    lits_libres INTEGER      NOT NULL CHECK (lits_libres >= 0 AND lits_libres <= lits_total)
);

-- Une clinique ne peut pas avoir deux fois la même spécialité ("Cardiologie" = "cardiologie")
CREATE UNIQUE INDEX uk_specialite_clinique_nom ON specialite (clinique_id, LOWER(nom));
