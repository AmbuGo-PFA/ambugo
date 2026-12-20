-- Nom du client (prénom + nom du token), recopié dans demande.creee
-- pour que l'ambulancier et la clinique voient qui ils transportent.
ALTER TABLE demande_transport ADD COLUMN nom_client VARCHAR(120);
