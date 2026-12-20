-- Nom du client et trajet recopiés depuis demande.creee :
-- l'ambulancier les voit dans « Mes missions » et « Mes offres », l'administrateur dans la supervision.
ALTER TABLE demande ADD COLUMN nom_client VARCHAR(120);
ALTER TABLE demande ADD COLUMN adresse_depart VARCHAR(255);
ALTER TABLE demande ADD COLUMN adresse_destination VARCHAR(255);

CREATE INDEX idx_reservation_date ON reservation (date_creation DESC);
