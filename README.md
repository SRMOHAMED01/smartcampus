# SmartCampus · ENSA Khouribga

**Portail universitaire de démonstration · Gestion pédagogique et réservation de salles**

Un étudiant veut travailler avec son groupe dans une salle informatique. Comment savoir si la salle est libre, obtenir une autorisation et retrouver la décision sans contacter plusieurs services ? SmartCampus réunit le planning, les demandes de réservation et leur suivi dans un même portail. Le même compte donne accès aux cours, aux résultats et aux démarches liées aux absences.

[Présentation et rapport](docs/rapport-soutenance.md) · [Démarrage](#lancer-la-démonstration) · [Matrice des API](docs/api-verification.md) · [Déploiement](k8s/README.md)

## Objectifs du projet

- **Étudiant** — retrouver sa prochaine séance, ses supports, ses notes publiées et les démarches en attente.
- **Professeur** — gérer l’appel et les évaluations de ses cours, partager des documents et examiner les justificatifs.
- **Administration** — organiser les ressources communes, arbitrer les demandes concurrentes et suivre les opérations sensibles.

Le portail public présente l’école, ses actualités, six filières, les enseignants et la vie associative. Les données pédagogiques proviennent de la base de démonstration. Ce projet universitaire ne constitue pas le système officiel de l’école.

## Architecture

```mermaid
flowchart LR
    U[Navigateur React] -->|Développement| V[Vite 5173]
    V -->|Proxy API| S[Spring Boot 8080]
    U -->|Interface intégrée au JAR| S
    S --> A[Spring Security et contrôleurs REST]
    A --> B[Services métier]
    B --> R[Dépôts JPA et JDBC]
    R --> P[(PostgreSQL)]
    S -->|Spring Session JDBC| P
```

Le [frontend](frontend/src) adapte la navigation au rôle. Le [backend](src/main/java/ma/ensa/smartcampus) contrôle les droits à chaque requête. Les contrôleurs traduisent les requêtes HTTP, les services appliquent les règles métier et les dépôts interrogent PostgreSQL. Les migrations versionnées permettent de faire évoluer une installation existante.

## Salles du campus

| Bloc | Salles | Affectation dans la démonstration |
| --- | --- | --- |
| A | A1, A2, A3 | Génie électrique et industriel |
| B | B1, B2, B3 | Cybersécurité |
| C | C01, C02, Info1, Info2 | Mathématiques et informatique |
| D | D1, D2, D3 | Bloc D |
| E et T | E1, E2, E3, T | Génie des procédés |
| F | F1 à F12 | Bloc F |
| Espaces communs | Amphi 1, Amphi 2, Amphithéâtre, Bibliothèque | Campus |

Dans **Salles**, saisir `C` pour regrouper les quatre salles du département ou `Info2` pour cibler une salle. La recherche accepte les mots sans accents. Les filtres de date, d’horaire, de capacité et d’équipement réduisent les résultats. Les bureaux de la direction et des responsables d’année restent hors réservation. Les capacités et les équipements sont illustratifs.

## Accès rapide

| Espace | Parcours |
| --- | --- |
| [Accueil public](http://127.0.0.1:8080/) | Actualités datées, agenda, chiffres clés, formations, annuaire, clubs et partenaires. |
| [Connexion](http://127.0.0.1:8080/connexion) | Choisir son rôle puis saisir ses identifiants universitaires. |
| [Portail](http://127.0.0.1:8080/campus) | Tableau de bord, notifications, profil et outils du rôle connecté. |
| [Swagger UI](http://127.0.0.1:8080/swagger-ui/index.html) | Documentation interactive après connexion administrateur dans le même navigateur. |

## Lancer la démonstration

Avec Docker et Compose v2, lancez cette commande depuis la racine du dépôt.

```sh
docker compose up -d --build --wait --wait-timeout 150
```

Ouvrez [l’accueil](http://localhost:8080/), puis [Mon espace](http://localhost:8080/campus). Sur une base de démonstration initialisée par [docker/init.sql](docker/init.sql), les trois comptes suivants utilisent le mot de passe `Passw0rd!2026`.

| Rôle | Adresse | Parcours à essayer |
| --- | --- | --- |
| Étudiant | `etudiant@usms.ac.ma` | Consulter ses cours, ses examens, ses notes et ses absences. |
| Professeur | `prof.ahmed@usms.ac.ma` | Faire l’appel pour une séance du jour et enregistrer les notes d’un étudiant. |
| Administrateur | `admin@usms.ac.ma` | Consulter les utilisateurs, les cours, les examens et le planning général. |

Les étudiants et professeurs peuvent demander une salle du lundi au vendredi entre 8 h et 18 h, sur 180 jours à compter d’aujourd’hui. Choisissez une date dans le calendrier ou parcourez les semaines avec les flèches. Sélectionnez un horaire, une capacité et des équipements. L’administrateur approuve ou refuse la demande dans **Réservations de salles**. Le demandeur consulte la décision dans **Mes réservations** et peut annuler avant le début du créneau.

Le service `frontend` publie [React sur le port 3000](http://localhost:3000) via Nginx. Son [Dockerfile](frontend/Dockerfile) produit une image indépendante. Nginx sert les fichiers compilés et relaie les appels API et la connexion vers `api:8080` sur le réseau Compose. Pour reconstruire les deux images après une mise à jour, exécutez `docker compose up -d --build --wait frontend`. Définissez `FRONTEND_PORT` si le port 3000 est occupé. Le JAR conserve son interface intégrée pour les déploiements existants.

Compose publie Java sur le port **8080** et PostgreSQL sur **127.0.0.1:5433**. Le serveur Java du conteneur joint PostgreSQL via `postgres:5432`. Le premier démarrage initialise le volume `postgres_data`. Le service `migrate` applique ensuite [docker/rooms.sql](docker/rooms.sql), y compris sur une base SmartCampus existante. Sa sortie avec le code 0 est normale. Pour arrêter les services en conservant les données, utilisez `docker compose down`.

### Démarrage isolé si le port 5433 ou les plages Docker sont indisponibles

Cette variante conserve les ports 3000 et 8080 et garde PostgreSQL sur le réseau interne. Elle utilise un volume distinct de la stack principale. Les données déjà présentes dans le projet Compose `smartcampus` ne sont pas reprises. Vérifiez que `10.231.87.0/24` est libre ou définissez `CAMPUS_SUBNET` avec un autre sous-réseau disponible. Utilisez une version de Compose prenant en charge `!reset`.

```sh
docker compose -p smartcampus-routing -f compose.yaml -f compose.isolated.yaml up -d --build --wait --wait-timeout 240
```

Lancer une seule variante à la fois. Pour arrêter celle-ci en conservant les données, utilisez `docker compose -p smartcampus-routing -f compose.yaml -f compose.isolated.yaml stop`.

## Développer en local

Prévoyez un **JDK 17 ou plus récent**, Maven 3.9, Node.js 22.12 ou plus récent et PostgreSQL. Vérifiez `java -version` et `mvn -version` dans le terminal qui servira à compiler. Si `mvn` est introuvable, ajoutez le répertoire `bin` de Maven au `PATH`. Si Maven indique Java 8 alors que `javac` utilise un JDK récent, corrigez `JAVA_HOME`. Sous PowerShell, ces commandes sélectionnent le JDK du compilateur pour la session en cours.

```powershell
javac -version
$env:JAVA_HOME = Split-Path (Split-Path (Get-Command javac.exe).Source -Parent) -Parent
mvn -version
```

### Préparer la base

Pour utiliser uniquement PostgreSQL et les migrations de Compose, laissez le port 5433 libre et exécutez les commandes suivantes.

```sh
docker compose up -d --wait postgres
docker compose run --rm migrate
```

En l’absence de variables de connexion, Java utilise `jdbc:postgresql://localhost:5433/smartcampus`, avec `smartcampus` comme utilisateur et mot de passe. Si vous changez le port ou les identifiants, définissez ensemble `DB_URL`, `DB_USER` et `DB_PASSWORD` dans le terminal qui lance Java. Une configuration partielle produit une erreur de connexion.

Si vous disposez déjà d’un serveur PostgreSQL, vous pouvez vous passer de Compose. Créez une **base vide dédiée à la démonstration**. L’exemple PowerShell ci-dessous suppose un serveur sur le port 5432, une base `smartcampus` et un utilisateur `smartcampus` autorisé à créer les tables. Adaptez les trois valeurs à votre installation.

```powershell
$env:DB_URL = 'jdbc:postgresql://127.0.0.1:5432/smartcampus'
$env:DB_USER = 'smartcampus'
$env:DB_PASSWORD = 'smartcampus'
psql -h 127.0.0.1 -p 5432 -U $env:DB_USER -d smartcampus -v ON_ERROR_STOP=1 -f docker/init.sql -f docker/rooms.sql
```

### Compiler et démarrer

Compilez d’abord React pour que Maven inclue `frontend/dist` dans le JAR. Sous Windows, arrêtez le processus qui utilise `target/smartcampus.jar` avant de lancer `mvn clean verify`. Libérez le port 8080 ou choisissez un autre port au démarrage.

```sh
npm --prefix frontend ci
npm --prefix frontend test
npm --prefix frontend run build
mvn clean verify
java -jar target/smartcampus.jar
```

Vérifiez [le serveur](http://localhost:8080/health) et [la disponibilité de la base](http://localhost:8080/ready). Une réponse avec le statut 200 sur `/ready` indique que les tables attendues sont accessibles.

- Pour limiter l’écoute à votre machine, définissez `BIND_ADDRESS=127.0.0.1` avant de lancer Java. Le port se règle via `PORT` ou un argument, par exemple `java -jar target/smartcampus.jar 8081`.
- Pour le rechargement à chaud, gardez Java sur 8080 et lancez `npm --prefix frontend run dev` dans un deuxième terminal. Ouvrez l’adresse affichée par Vite. Le [proxy Vite](frontend/vite.config.js) relaie les requêtes de l’API et de connexion vers Java.

## Parcours et autorisations

- **Étudiant** — consulter les notes publiées et les absences, déposer un justificatif PDF, JPEG ou PNG et télécharger les supports des cours suivis.
- **Professeur** — faire l’appel, traiter les justificatifs, saisir ou corriger les notes puis les publier, déposer un support de cours. La saisie de l’appel est limitée par défaut au jour de la séance.
- **Administrateur** — gérer les comptes, les filières, les groupes, les cours, les emplois du temps, les examens, les salles et les équipements. Les paramètres et le journal d’audit sont accessibles dans Administration.
- **Imports** — télécharger le modèle de la rubrique, choisir un CSV UTF-8 de 1 à 500 lignes et de 256 Kio maximum, prévisualiser puis confirmer. Les tableaux de notes, d’absences et du planning proposent des exports PDF et CSV.

## API et sessions

La [matrice des routes et des rôles](docs/api-verification.md) décrit les appels React, les contrôleurs et les tests directs et via Vite. Le portail appelle `GET /api/v1/session`. Un visiteur reçoit 200 et `{"authenticated":false}`. Après connexion, la réponse contient `authenticated: true` et les champs du profil. Les appels privés restent protégés. Voir [tous les contrôleurs et leurs consommateurs React](docs/routes.md).

Springdoc génère la [spécification OpenAPI](http://127.0.0.1:8080/v3/api-docs) depuis les contrôleurs. Swagger et le schéma exigent le rôle administrateur. Les opérations réservées aux professeurs ou étudiants nécessitent la session correspondante avec un client HTTP.

1. Appeler `GET /api/v1/csrf` et conserver le cookie et la valeur `token`.
2. Envoyer `POST /login` en formulaire URL-encodé avec `email`, `password` et, pour la connexion par espace, `role`. Transmettre le jeton via `X-CSRF-TOKEN`.
3. Après le statut 204, conserver le cookie renouvelé et récupérer un nouveau jeton pour les écritures. Vérifier le compte via `GET /api/v1/session`.
4. Envoyer `POST /logout` avec le jeton. Une session absente ou expirée entraîne un statut 401 sur les API privées. Un rôle insuffisant ou un jeton invalide entraîne un statut 403.

Spring Session conserve les sessions pendant quatre heures d’inactivité. Une modification du profil utilisateur, du rôle, du mot de passe ou de l’activation du compte invalide les anciennes sessions à la requête suivante. En HTTPS, activer `COOKIE_SECURE=true`. Les comptes de démonstration sont publics.

## Tests HTTP

Utiliser une base de démonstration isolée. Les scripts créent des demandes, modifient des présences et des notes et ajustent temporairement la règle du jour d’appel. La variable `TEST_URL` sélectionne le serveur, par défaut `http://127.0.0.1:8080`.

```sh
node tests/api-routes.mjs
node tests/rooms.mjs
node tests/attendance.mjs
```

Avec Python, Playwright et Chrome installés, lancez `python tests/browser-console.py` sur la base de démonstration. Le scénario utilise Vite sur 5173 par défaut. Définissez `TEST_URL=http://127.0.0.1:3000` pour tester Nginx. Il vérifie le chargement des polices, le retour 404 pour une police inexistante, la connexion des trois rôles, les pages autorisées et les rubriques administratives.

## Données et maintenance

Flyway initialise le schéma de base, puis Liquibase applique les évolutions avant la validation JPA. Ajouter les nouvelles migrations dans [le changelog](src/main/resources/db/changelog/db.changelog-master.xml).

Les avis, les chiffres et les clubs se réfèrent au [site de l’ENSA Khouribga](http://ensak.usms.ac.ma/ensak/). Le panorama des formations est une illustration générée par IA. La sélection de décembre 2026 est statique. Mettre à jour [CampusNews.jsx](frontend/src/public/CampusNews.jsx) à partir des [avis officiels](http://ensak.usms.ac.ma/ensak/category/news/). Les 65 fiches de [l’annuaire local](frontend/src/faculty.json) sont distinctes de l’effectif institutionnel de 66 enseignants-chercheurs.

## Livraison

Le [Dockerfile](Dockerfile) exécute les tests React et Java et embarque le frontend dans le JAR. [Jenkins](Jenkinsfile) construit une image par build et archive le JAR. Le paramètre `DEPLOY_TARGET` sélectionne Compose ou le déploiement Kubernetes piloté par Ansible et Terraform. Les prérequis figurent dans le [guide Kubernetes et Terraform](k8s/README.md).
