#!/usr/bin/env bash
# AmbuGo en ligne : à lancer SUR LA VM Azure, depuis le dossier du projet (~/ambugo).
#
#   ./scripts/azure-appli.sh            installe ou met à jour l'application (git pull + construction + démarrage)
#   ./scripts/azure-appli.sh arreter    arrête l'application (PostgreSQL, Kafka et Keycloak continuent)
#   ./scripts/azure-appli.sh etat       liste les conteneurs et leur état
#   ./scripts/azure-appli.sh logs demande-service    affiche les logs d'un service
#
# Le fichier .env (jamais dans Git) doit contenir DOMAIN, par exemple :
#   DOMAIN=ambugo.francecentral.cloudapp.azure.com

set -euo pipefail
cd "$(dirname "$0")/.."

[ -f .env ] || { echo "Fichier .env introuvable dans $(pwd)"; exit 1; }
set -a; . ./.env; set +a

FICHIERS="docker-compose.yml:docker-compose.override.yml:docker-compose.prod.yml"
[ -f docker-compose.override.yml ] || FICHIERS="docker-compose.yml:docker-compose.prod.yml"
export COMPOSE_FILE="$FICHIERS"

APPLI="config-service discovery-service gateway-service user-service demande-service ambulance-service reservation-service clinique-service frontend"

case "${1:-installer}" in
  arreter)
    docker compose stop $APPLI
    echo "Application arrêtée. Pour la relancer : ./scripts/azure-appli.sh"
    exit 0 ;;
  etat)
    docker compose ps
    exit 0 ;;
  logs)
    docker compose logs --tail 100 -f "${2:?Donnez le nom du service, par exemple demande-service}"
    exit 0 ;;
  installer) ;;
  *) echo "Commande inconnue : $1"; exit 1 ;;
esac

if [ -z "${DOMAIN:-}" ]; then
  echo "Ajoutez d'abord le nom DNS de la VM dans .env, par exemple :"
  echo "  echo 'DOMAIN=ambugo.francecentral.cloudapp.azure.com' >> .env"
  exit 1
fi

# « docker compose » tout court lira aussi les trois fichiers
grep -q '^COMPOSE_FILE=' .env || echo "COMPOSE_FILE=$FICHIERS" >> .env

if [ -f docker-compose.override.yml ] && ! grep -q 19092 docker-compose.override.yml; then
  echo "Attention : pas d'écoute Kafka interne 19092 dans docker-compose.override.yml."
  echo "Mettez la bonne adresse dans .env (KAFKA_INTERNE=kafka:<port>) si les services n'arrivent pas à joindre Kafka."
fi

echo "== Mise à jour du code"
git pull --ff-only

echo "== Construction des images et démarrage (la première fois : 20 à 30 minutes)"
docker compose up -d --build

echo "== Keycloak : autorisation de https://$DOMAIN pour la connexion"
KC="docker compose exec -T keycloak /opt/keycloak/bin/kcadm.sh"
for i in $(seq 1 40); do
  if $KC config credentials --server http://localhost:8080 --realm master \
       --user "${KEYCLOAK_ADMIN_USER:-admin}" --password "${KEYCLOAK_ADMIN_PASSWORD:?KEYCLOAK_ADMIN_PASSWORD manque dans .env}" >/dev/null 2>&1; then
    break
  fi
  [ "$i" = 40 ] && { echo "Keycloak ne répond pas (mot de passe admin ?)"; exit 1; }
  sleep 5
done
ID=$($KC get clients -r ambugo -q clientId=ambugo-frontend --fields id --format csv --noquotes | tr -d '\r')
LOCAL='"http://localhost:5173/*","http://localhost:8081/*","http://localhost:8082/*","http://localhost:8083/*","http://localhost:8084/*","http://localhost:8085/*"'
ORIGINES='"http://localhost:5173","http://localhost:8081","http://localhost:8082","http://localhost:8083","http://localhost:8084","http://localhost:8085"'
$KC update "clients/$ID" -r ambugo \
  -s "redirectUris=[$LOCAL,\"https://$DOMAIN/*\"]" \
  -s "webOrigins=[$ORIGINES,\"https://$DOMAIN\"]" \
  -s "attributes.\"post.logout.redirect.uris\"=http://localhost:5173/*##https://$DOMAIN/*"

echo
echo "C'est prêt. Les services mettent encore 2 à 3 minutes à démarrer, puis ouvrez :"
echo "  https://$DOMAIN"
