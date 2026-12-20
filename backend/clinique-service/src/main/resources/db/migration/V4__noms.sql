-- Nom du patient (demande.creee) et de l'ambulancier (reservation.confirmee),
-- affichés dans les demandes d'admission de la clinique.
ALTER TABLE admission ADD COLUMN nom_client VARCHAR(120);
ALTER TABLE admission ADD COLUMN nom_ambulancier VARCHAR(120);
