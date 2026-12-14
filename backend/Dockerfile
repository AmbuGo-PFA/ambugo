# syntax=docker/dockerfile:1
# Une seule recette pour les 8 services Spring.
# Étape 1 : Maven compile tout le backend une fois (le cache évite de retélécharger les dépendances).
# Étape 2 : on garde seulement le .jar du service demandé (argument SERVICE) avec un Java 17 léger.

FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY . .
ENV MAVEN_OPTS="-Xmx1g"
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -DskipTests package

FROM eclipse-temurin:17-jre
ARG SERVICE
WORKDIR /app
COPY --from=build /src/${SERVICE}/target/${SERVICE}-*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
