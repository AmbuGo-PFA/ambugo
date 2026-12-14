# AmbuGo en ligne sur la VM Azure

Une fois installé : on allume la VM, on attend 2 à 3 minutes, on ouvre `https://<DOMAIN>`.
Rien à lancer sur les PC.

## Les fichiers

| Fichier | Rôle |
|---|---|
| `docker-compose.yml` | PostgreSQL, Kafka, Keycloak (déjà sur la VM) |
| `docker-compose.prod.yml` | les 8 services Spring + le frontend, seulement sur la VM |
| `backend/Dockerfile` | une recette pour les 8 services (argument `SERVICE`) |
| `frontend/Dockerfile` | construit le site React et le sert avec Caddy |
| `frontend/Caddyfile` | HTTPS automatique ; `/api` → gateway, `/realms` → Keycloak, le reste → site |
| `scripts/azure-appli.sh` | installer / mettre à jour, arrêter, voir l'état ou les logs |

Seul Caddy est visible depuis Internet (ports 80 et 443). Les services Spring restent internes.

## Première installation (une seule fois)

1. Portail Azure → adresse IP publique de la VM → **Configuration** :
   adresse **statique**, et **Étiquette du nom DNS** = `ambugo` → `ambugo.<région>.cloudapp.azure.com`.
2. Réseau de la VM (NSG) : autoriser les ports **80** et **443** depuis **Internet (Any)**.
3. Sur la VM :
   ```bash
   cd ~/ambugo
   git pull
   echo 'DOMAIN=ambugo.francecentral.cloudapp.azure.com' >> .env
   ./scripts/azure-appli.sh
   ```

## Ensuite

- Mettre à jour après un merge : `./scripts/azure-appli.sh`
- Arrêter l'application : `./scripts/azure-appli.sh arreter`
- État : `./scripts/azure-appli.sh etat` — logs : `./scripts/azure-appli.sh logs demande-service`

Quand l'application en ligne tourne, ne lancez pas en même temps les services sur vos PC :
ils partageraient la même base et les mêmes messages Kafka.
