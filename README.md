# SmartCampus · ENSA Khouribga

SmartCampus réunit un site public et un espace universitaire adapté au rôle de l’utilisateur. Le serveur Java 17 utilise le `HttpServer` du JDK, Gson et JDBC avec PostgreSQL. Le projet se construit avec Maven sans dépendance à Spring Boot. React et Vite assurent l’interface.

## Lancer la démonstration

Avec Docker et Compose v2, lancez cette commande depuis la racine du dépôt.

```sh
docker compose up -d --build --wait --wait-timeout 150
```

Ouvrez [l’accueil](http://localhost:8080/), puis [Mon espace](http://localhost:8080/campus). Sur une base de démonstration initialisée par [docker/init.sql](docker/init.sql), les trois comptes suivants utilisent le mot de passe `Passw0rd!2026`.

| Rôle | Adresse | Parcours à essayer |
| --- | --- | --- |
| Étudiant | `etudiant@usms.ac.ma` | Consulter ses cours, ses examens, ses notes et ses absences. |
| Professeur | `prof.ahmed@usms.ac.ma` | Faire l’appel pour une séance passée et enregistrer les notes d’un étudiant. |
| Administrateur | `admin@usms.ac.ma` | Consulter les utilisateurs, les cours, les examens et le planning général. |

Les trois rôles peuvent réserver une salle. Dans **Salles d’étude**, choisissez demain, filtrez par heure, capacité ou équipement, puis confirmez un créneau. Dans une fenêtre privée, connectez-vous avec un autre compte. Le créneau n’est plus proposé pour cette salle. Revenez au premier compte pour l’annuler dans **Mes réservations**.

Compose publie Java sur le port **8080** et PostgreSQL sur **127.0.0.1:5433**. Le serveur Java du conteneur joint PostgreSQL via `postgres:5432`. Le premier démarrage initialise le volume `postgres_data`. Le service `migrate` applique ensuite [docker/rooms.sql](docker/rooms.sql), y compris sur une base SmartCampus existante. Sa sortie avec le code 0 est normale. Pour arrêter les services en conservant les données, utilisez `docker compose down`.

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

Vérifiez [le serveur](http://localhost:8080/health) et [la disponibilité de la base](http://localhost:8080/ready). Une réponse vide avec le statut 200 sur `/ready` indique que les tables attendues sont accessibles.

- Pour limiter l’écoute à votre machine, définissez `BIND_ADDRESS=127.0.0.1` avant de lancer Java. Le port se règle via `PORT` ou un argument, par exemple `java -jar target/smartcampus.jar 8081`.
- Pour le rechargement à chaud, gardez Java sur 8080 et lancez `npm --prefix frontend run dev` dans un deuxième terminal. Ouvrez l’adresse affichée par Vite. Le [proxy Vite](frontend/vite.config.js) relaie les requêtes de l’API et de connexion vers Java.
- Sans compilation de React, le serveur conserve un formulaire de connexion et un tableau de bord HTML simplifié en lecture seule. Pour retrouver l’interface complète, reconstruisez le frontend puis le JAR.

### Tester les parcours HTTP

Utilisez une **base de démonstration isolée** avec le JAR complet en cours d’exécution. Les scripts visent `http://127.0.0.1:8080` par défaut. La variable `TEST_URL` permet de choisir une autre instance.

```sh
node tests/rooms.mjs
node tests/attendance.mjs
```

Le premier script vérifie les liens directs, le renouvellement du cookie lors d’un changement de compte, les accès, le cas d’une salle inconnue et les réservations concurrentes. Il crée puis annule une réservation pour demain à 10 h. Le second vérifie les sessions, les tableaux de bord, les corrections de notes, les inscriptions et la confidentialité des résultats. Il modifie aussi un appel de la semaine précédente.

## Structure du projet

| Dossier | Responsabilité |
| --- | --- |
| [frontend/src/public](frontend/src/public) | Accueil, formations et annuaire des professeurs. |
| [frontend/src/campus](frontend/src/campus) | Connexion, tableau de bord, emploi du temps, absences, notes et réservations. |
| [frontend/src/shared](frontend/src/shared) | `api.js` traite les réponses et signale les expirations de session. `useResource.js` gère les chargements, les actualisations et l’annulation des requêtes obsolètes. |
| [routes.js](frontend/src/routes.js) et [planning.js](frontend/src/planning.js) | Liens directs et vues par rôle, calcul des dates, regroupement des séances et filtrage des salles disponibles. |
| [controllers](src/main/java/ma/ensa/smartcampus/controllers) | Chaque contrôleur déclare ses chemins et méthodes HTTP dans `registerRoutes`, valide les entrées et produit la réponse. |
| [http](src/main/java/ma/ensa/smartcampus/http) | Correspondance exacte des routes, lecture du JSON, vérification des droits et traitement des exceptions. |
| [academics](src/main/java/ma/ensa/smartcampus/academics) et [rooms](src/main/java/ma/ensa/smartcampus/rooms) | Requêtes SQL des tableaux de bord, cours, notes, présences et salles, ainsi que règles horaires des réservations. |
| [auth](src/main/java/ma/ensa/smartcampus/auth) et [util](src/main/java/ma/ensa/smartcampus/util) | Authentification, sessions, heure de Casablanca et connexions à PostgreSQL. |

[SmartCampusApp.java](src/main/java/ma/ensa/smartcampus/SmartCampusApp.java) démarre le serveur et enregistre les contrôleurs. Pour ajouter une route, déclarez-la dans le contrôleur responsable. Si vous créez un contrôleur, enregistrez-le aussi dans `SmartCampusApp.routes()`. Le [routeur](src/main/java/ma/ensa/smartcampus/http/Router.java) distingue les chemins inconnus des méthodes non autorisées.

Les tests Java couvrent les contrôles d’accès, l’expiration des sessions, les erreurs HTTP et les règles de réservation. Les tests React exécutés par Node.js vérifient les requêtes, les liens, les filtres et les dates sans base de données.

## Pages et API

La page publique `/` présente l’école, les formations et l’annuaire. L’espace personnel s’ouvre via `/campus`. Les liens directs `/emploi-du-temps`, `/notes`, `/absences`, `/salles` et `/reservations` respectent le rôle connecté. Les anciens liens `/dashboard/etudiant`, `/dashboard/professeur` et `/dashboard/admin` redirigent vers `/login` si la session ou le rôle ne correspond pas.

Les requêtes sous `/api/v1/` exigent le cookie `SESSIONID`. Pour les écritures, envoyez aussi l’en-tête `X-SmartCampus: 1`. Les corps JSON sont limités à 1 024 octets, le formulaire de connexion à 8 192 octets.

| Contrôleur | Requête | Résultat |
| --- | --- | --- |
| `AuthController` | `GET /login` et `POST /login` | Formulaire puis authentification avec `email` et `password` encodés en URL. Avec `X-SmartCampus: 1`, le succès renvoie 204 et le cookie. Sans cet en-tête, le succès redirige vers le tableau de bord du rôle. |
| `AuthController` | `GET /api/v1/session` | Identifiant, nom, rôle, filière, groupe et heure du campus. |
| `AuthController` | `GET /logout` | Invalide la session, efface le cookie et redirige vers `/`. |
| `DashboardController` | `GET /api/v1/dashboard` | Annonces, cours et examens selon le rôle. Les professeurs et administrateurs ont accès aux réunions. Seul l’administrateur reçoit la liste des utilisateurs. |
| `AttendanceController` | `GET /api/v1/week/{offset}` | Planning de la semaine courante avec `0`, de la précédente avec `-1` ou de la suivante avec `1`. |
| `AttendanceController` | `POST /api/v1/attendance` | Appel du professeur avec `session`, `student`, `date` au format AAAA-MM-JJ et `status` parmi `Présent`, `Absent` et `Justifié`. |
| `GradeController` | `GET /api/v1/grades` | Notes et absences cumulées par cours pour le professeur ou l’étudiant. |
| `GradeController` | `POST /api/v1/grades` | Le professeur envoie `course`, `student`, `cc`, `tp`, `exam` et `result`. Chaque note, y compris la finale saisie manuellement, doit être comprise entre 0 et 20 avec deux décimales au maximum. |
| `RoomController` | `GET /api/v1/rooms` | Horloge, catalogue et créneaux réservés. Seul le propriétaire reçoit l’identifiant de sa réservation. |
| `RoomController` | `POST /api/v1/bookings` | `room` et `hour` entiers, `day` au format AAAA-MM-JJ. Création 201, créneau invalide 400, salle inconnue 404, conflit 409. |
| `RoomController` | `DELETE /api/v1/bookings/{id}` | Annulation par le propriétaire avant le début du créneau. Retourne 200 ou 404. |
| `HealthController` | `GET /health` et `GET /ready` | État du processus et accès au schéma PostgreSQL. Ces contrôles sont publics. |

Les erreurs de l’API renvoient un objet JSON, par exemple `{"status":404,"message":"Route inconnue."}`. Un appel sans session reçoit 401, une action interdite 403 et une méthode non autorisée 405 avec l’en-tête `Allow`. Un corps trop volumineux produit 413. Le serveur renvoie 503 en cas d’erreur SQL et 500 en cas d’erreur interne inattendue.

## Règles et limites de la démonstration

- Les séances se répètent chaque semaine sans calendrier de vacances. La table `inscriptions` détermine les étudiants du cours. Une séance avec groupe ne concerne que les inscrits de ce groupe. Le professeur renseigne l’appel dès le début de la séance. Chaque sélection est enregistrée immédiatement. Les étudiants ne voient que leur statut.
- Les six salles d’étude sont distinctes des salles de cours. Les réservations durent une heure, entre 8 h et 18 h, aujourd’hui et les six jours suivants à l’heure de Casablanca. PostgreSQL empêche deux réservations simultanées pour la même salle ou le même utilisateur. L’interface actualise les disponibilités chaque minute.
- Les comptes et les affectations sont fictifs. Les 65 fiches de [faculty.json](frontend/src/faculty.json) proviennent de l’[annuaire public de l’ENSAK](http://ensak.usms.ac.ma/ensak/professeurs-ensak-2/) relevé le 12 décembre 2026. Elles ne créent aucun compte et ne se synchronisent pas automatiquement. Consultez aussi les [horaires officiels](http://ensak.usms.ac.ma/ensak/emplois-du-temps/) et le [cycle ingénieur](http://ensak.usms.ac.ma/ensak/cycle-ingenieur/).
- Les sessions restent en mémoire, expirent après quatre heures et disparaissent au redémarrage. Les comptes de démonstration utilisent des mots de passe en clair. Réservez cette configuration à un environnement de test isolé. Avant toute exposition publique, remplacez ces comptes, stockez les mots de passe sous forme d’empreintes adaptées et activez HTTPS avec `COOKIE_SECURE=true`.

## Livraison

Le [Dockerfile](Dockerfile) exécute les tests React et Java, puis embarque le frontend et le pilote JDBC dans le JAR. [Jenkins](Jenkinsfile) construit une image par numéro de build, déploie avec Compose, vérifie l’accueil et la disponibilité de la base et archive le JAR. Le [guide Kubernetes et Terraform](k8s/README.md) décrit le déploiement sur un cluster existant.
