# Étape 1 : construction du site React (npm run build -> dossier dist)
FROM node:20-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
# Adresse publique de Keycloak, écrite dans le site au moment de la construction
ARG VITE_KEYCLOAK_URL
ENV VITE_KEYCLOAK_URL=$VITE_KEYCLOAK_URL
RUN npm run build

# Étape 2 : Caddy sert le site, fait suivre /api et Keycloak, et gère le certificat HTTPS
FROM caddy:2-alpine
COPY --from=build /app/dist /srv
COPY Caddyfile /etc/caddy/Caddyfile
