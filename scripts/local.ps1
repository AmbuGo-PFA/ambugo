# AmbuGo : basculer entre l'infrastructure locale (Docker sur ce PC) et le serveur partagé Azure.
#
#   .\scripts\local.ps1          -> mode LOCAL  : démarre PostgreSQL, Kafka et Keycloak dans Docker
#   .\scripts\local.ps1 -Azure   -> mode AZURE  : arrête Docker et remet le frontend sur le serveur partagé
#
# Aucun mot de passe ici : en local, les comptes sont ceux de docker-compose.yml (ambugo / ambugo, admin / admin).

param([switch]$Azure)

$ErrorActionPreference = 'Stop'
$racine = Split-Path -Parent $PSScriptRoot
Set-Location $racine
$envLocal   = Join-Path $racine 'frontend\.env.local'   # lu par Vite : URL du Keycloak Azure
$envServeur = Join-Path $racine 'frontend\.env.serveur' # copie mise de côté, ignorée par Vite

function Titre($texte) { Write-Host ''; Write-Host "== $texte ==" -ForegroundColor Cyan }

# Variables Windows (utilisateur) qui envoient les services vers Azure.
# En local, on les met de côté sous le nom AMBUGO_AZURE_<nom> ; -Azure les remet.
# Le mot de passe reste ainsi dans Windows, jamais dans un fichier ni dans Git.
$variablesAzure = 'DB_HOST', 'DB_PASSWORD', 'KEYCLOAK_URL', 'KAFKA_SERVERS'
function Lire($nom) { [Environment]::GetEnvironmentVariable($nom, 'User') }
function Ecrire($nom, $valeur) { [Environment]::SetEnvironmentVariable($nom, $valeur, 'User') }

if ($Azure) {
    Titre 'Retour au serveur partagé Azure'
    if (Test-Path $envServeur) {
        Move-Item -Force $envServeur $envLocal
        Write-Host 'Frontend : frontend\.env.local remis (Keycloak Azure).'
    } else {
        Write-Host 'Frontend : rien à remettre (pas de frontend\.env.serveur).' -ForegroundColor Yellow
    }
    foreach ($v in $variablesAzure) {
        $garde = Lire "AMBUGO_AZURE_$v"
        if ($garde) { Ecrire $v $garde; Ecrire "AMBUGO_AZURE_$v" $null; Write-Host "Variable Windows $v remise." }
    }
    docker compose stop | Out-Null
    Write-Host 'Docker : conteneurs AmbuGo arrêtés (les données sont gardées).'
    Write-Host ''
    Write-Host 'FERME puis ROUVRE IntelliJ (il ne relit les variables Windows qu''au démarrage),' -ForegroundColor Yellow
    Write-Host 'puis relance les services et npm run dev. La VM Azure doit être allumée et ton IP autorisée.'
    exit 0
}

Titre '1. Docker'
try { docker info *> $null } catch { }
if ($LASTEXITCODE -ne 0) {
    Write-Host 'Docker Desktop ne répond pas : lance-le, attends la baleine verte, puis relance ce script.' -ForegroundColor Red
    exit 1
}
docker compose up -d
if ($LASTEXITCODE -ne 0) { Write-Host 'docker compose a échoué (voir le message au-dessus).' -ForegroundColor Red; exit 1 }

Titre '2. PostgreSQL : une base par service'
$pret = $false
for ($i = 0; $i -lt 30; $i++) {
    docker exec ambugo-postgres pg_isready -U ambugo *> $null
    if ($LASTEXITCODE -eq 0) { $pret = $true; break }
    Start-Sleep -Seconds 2
}
if (-not $pret) { Write-Host 'PostgreSQL ne démarre pas : docker logs ambugo-postgres' -ForegroundColor Red; exit 1 }
# init-db.sql ne s'exécute qu'au tout premier démarrage : on crée les bases qui manqueraient (anciens volumes)
foreach ($base in 'ambugo_user', 'keycloak', 'ambugo_demande', 'ambugo_ambulance', 'ambugo_reservation', 'ambugo_clinique') {
    $existe = docker exec ambugo-postgres psql -U ambugo -d postgres -tAc "SELECT 1 FROM pg_database WHERE datname='$base'"
    if ($existe -ne '1') {
        docker exec ambugo-postgres psql -U ambugo -d postgres -c "CREATE DATABASE $base" | Out-Null
        Write-Host "Base $base créée."
    } else {
        Write-Host "Base $base : OK"
    }
}

Titre '3. Keycloak (jusqu''à 2 minutes au premier démarrage)'
$pret = $false
for ($i = 0; $i -lt 60; $i++) {
    try {
        $r = Invoke-WebRequest -UseBasicParsing -TimeoutSec 3 'http://localhost:8080/realms/ambugo'
        if ($r.StatusCode -eq 200) { $pret = $true; break }
    } catch { }
    Start-Sleep -Seconds 2
    Write-Host '.' -NoNewline
}
Write-Host ''
if (-not $pret) { Write-Host 'Keycloak ne répond pas : docker logs ambugo-keycloak' -ForegroundColor Red; exit 1 }
Write-Host 'Keycloak prêt : http://localhost:8080 (console : admin / admin)'

Titre '4. Frontend'
if (Test-Path $envLocal) {
    Move-Item -Force $envLocal $envServeur
    Write-Host 'frontend\.env.local mis de côté (frontend\.env.serveur) : le site utilisera Keycloak local.'
} else {
    Write-Host 'Déjà en local (pas de frontend\.env.local).'
}

Titre '5. Variables Windows Azure'
foreach ($v in $variablesAzure) {
    $valeur = Lire $v
    if ($valeur) { Ecrire "AMBUGO_AZURE_$v" $valeur; Ecrire $v $null; Write-Host "Variable Windows $v mise de côté." }
}
if ([Environment]::GetEnvironmentVariable('DB_HOST', 'Machine')) {
    Write-Host 'DB_HOST est aussi défini pour toute la machine : à retirer dans Paramètres > Variables d''environnement.' -ForegroundColor Red
}

Titre 'Prêt'
Write-Host 'FERME puis ROUVRE IntelliJ (il ne relit les variables Windows qu''au démarrage).' -ForegroundColor Yellow
Write-Host 'Puis lance : config-service, discovery-service, gateway-service, puis les 5 services métier'
Write-Host 'Puis : cd frontend ; npm run dev  ->  http://localhost:5173'
Write-Host ''
Write-Host 'Attention : la base locale est vide. Seul admin@ambugo.ma existe ;' -ForegroundColor Yellow
Write-Host 'recrée tes comptes de test (client, ambulancier, clinique) avec « Créer un compte ».'
