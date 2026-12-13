-- AMB-30 : infos affichées au client à côté de chaque offre (AMB-29),
-- recopiées au moment où l'ambulancier propose son prix.
ALTER TABLE offre ADD COLUMN nom_ambulancier VARCHAR(120);
ALTER TABLE offre ADD COLUMN distance_km DOUBLE PRECISION;
