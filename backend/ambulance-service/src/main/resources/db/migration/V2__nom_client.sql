-- Nom du client recopié depuis demande.creee, affiché dans « Demandes proches ».
ALTER TABLE demande_proposee ADD COLUMN nom_client VARCHAR(120);
-- « Demandes proches » est maintenant triée par date de réception (la plus récente d'abord)
CREATE INDEX idx_proposee_reception ON demande_proposee (ambulancier_id, date_creation DESC);
