# UniFlow

![CI](https://github.com/SqueezV2/gestion-etudiants/actions/workflows/ci.yml/badge.svg)

API de gestion des étudiants, des formations et des inscriptions. Le projet conserve le package `com.universite.gestion`, Java 21, Spring Boot 4.2.0, Spring Data JPA et PostgreSQL 16. L'interface `/` reste centrée sur les étudiants. [Swagger UI](http://localhost:8080/swagger-ui/index.html) permet de tester les trois ressources.

## Compiler et tester

Depuis la racine, en PowerShell avec un JDK 21 et `JAVA_HOME` configuré. Sous Linux ou macOS, utiliser `./mvnw` à la place de `.\mvnw.cmd`.

```powershell
.\mvnw.cmd -v
.\mvnw.cmd -Pjunit5 test
.\mvnw.cmd clean verify
```

Le profil `junit5` exécute les tests de service et de validation avec Jupiter 5.14.1. Le build normal rejoue ces tests et lance Spring Test avec Jupiter 6 géré par Boot, MockMvc, les repositories H2, Cucumber et Selenium. Prévoir Chrome et un pilote compatible ou l'accès réseau pour Selenium Manager. Pour tester sans navigateur, utiliser `.\mvnw.cmd test "-Dtest=!RunCucumberTest"`. Rapports sous `target/surefire-reports` et `target/cucumber-report`.

## Exécution locale

Démarrer PostgreSQL sur le port 5432. Pour une première installation avec les outils PostgreSQL dans le PATH et un administrateur `postgres`, créer le rôle et la base une seule fois. Choisir le mot de passe à l'invite.

```powershell
createuser -U postgres -P appuser
createdb -U postgres -O appuser universite
$env:DB_URL = 'jdbc:postgresql://localhost:5432/universite'
$env:DB_USERNAME = 'appuser'
$env:DB_PASSWORD = [Net.NetworkCredential]::new('', (Read-Host 'Mot de passe appuser' -AsSecureString)).Password
.\mvnw.cmd spring-boot:run
```

Après arrêt avec Ctrl+C, exécuter `Remove-Item Env:DB_PASSWORD`. Maven ne charge pas le fichier `.env` de Compose. Utiliser une base de développement dédiée. Hibernate met le schéma à jour au démarrage (`DDL_AUTO=update`). Après initialisation, `DDL_AUTO=validate` permet de contrôler un schéma existant sans le modifier.

## Docker Compose

Libérer le port 8080. Docker Compose v2 lit `.env` à la racine. Pour une première installation, copier le modèle et renseigner localement `POSTGRES_PASSWORD` avec une valeur unique. Garder les identifiants d'origine pour un volume existant. Ne jamais versionner ce fichier.

```powershell
if (!(Test-Path .env)) { Copy-Item .env.example .env }
notepad.exe .env
docker compose config --quiet
docker compose up --build
```

Dans un autre terminal, lancer `docker compose ps` et les appels API ci-dessous. Le service `web` attend PostgreSQL sur le réseau interne. Son contrôle HTTP interroge la disponibilité réelle de l'application. Le port de la base reste interne.

## API et vérification

| Collection | Champs POST et PUT | Filtres GET combinables |
| --- | --- | --- |
| `/api/etudiants` | `nom`, `email` unique | `nom`, `formationId` |
| `/api/formations` | `code` unique, `titre`, `capaciteMax` ≥ 1 | `code`, `titre` |
| `/api/inscriptions` | `etudiantId`, `formationId`, `statut` | `statut` |

Chaque collection accepte GET et POST (201). Ajouter `/{id}` pour GET, PUT complet et DELETE (204). Les filtres texte acceptent une partie de la valeur sans distinction de casse. La recherche par formation inclut tous les statuts. Une paire étudiant–formation est unique. Modifier l'inscription existante pour la réactiver. Seul `VALIDEE` consomme une place. Les autres valeurs sont `EN_ATTENTE` et `ANNULEE`. La date est générée côté serveur.

Les erreurs renvoient un champ `message`. Le code 400 signale une saisie invalide, 404 une ressource absente et 409 un doublon, une capacité dépassée ou une suppression bloquée par une inscription.

```powershell
$base = 'http://localhost:8080'
Invoke-RestMethod "$base/actuator/health/liveness"
Invoke-RestMethod "$base/actuator/health/readiness"
Invoke-RestMethod "$base/v3/api-docs" | Select-Object openapi
$ref = [guid]::NewGuid().ToString('N').Substring(0,10)
$e = Invoke-RestMethod "$base/api/etudiants" -Method Post -ContentType application/json -Body (@{nom='Sara';email="sara-$ref@example.org"} | ConvertTo-Json)
$f = Invoke-RestMethod "$base/api/formations" -Method Post -ContentType application/json -Body (@{code="DEV-$ref";titre='DevOps';capaciteMax=20} | ConvertTo-Json)
$i = Invoke-RestMethod "$base/api/inscriptions" -Method Post -ContentType application/json -Body (@{etudiantId=$e.id;formationId=$f.id;statut='VALIDEE'} | ConvertTo-Json)
Invoke-RestMethod "$base/api/etudiants?nom=sar&formationId=$($f.id)"
Invoke-RestMethod "$base/api/inscriptions/$($i.id)"
```

### Persistance et diagnostic Compose

Dans le même terminal, conserver `$i.id` et comparer la réponse avant et après redémarrage. `down -v` détruirait le volume. La simulation de panne suivante est réservée à l'environnement local de démonstration.

```powershell
docker compose down
docker compose up -d --wait
Invoke-RestMethod "$base/api/inscriptions/$($i.id)"
docker compose stop db
curl.exe -i "$base/actuator/health/readiness"
curl.exe -i "$base/actuator/health/liveness"
docker compose logs --tail=80 web db
docker compose start db
docker compose up -d --wait
Invoke-RestMethod "$base/api/inscriptions/$($i.id)"
```

La disponibilité inclut la base. La vivacité reste indépendante de PostgreSQL. Attendre le délai de connexion en cas de panne.

## Minikube et CI

Suivre le [guide Minikube](kubernetes/README.md) pour créer le Secret, déployer, vérifier le PVC et effectuer un rolling update. La CI vise `ghcr.io/squeezv2/gestion-etudiants` pour le dépôt actuel. Elle calcule le chemin depuis `GITHUB_REPOSITORY` et déploie le tag `sha-<commit>` sur un cluster éphémère. L'image doit être accessible depuis le cluster. Le guide local construit l'image directement dans Minikube.

[Modèle et backlog](docs/conception.md) · [Trame du rapport](docs/rapport.md)
