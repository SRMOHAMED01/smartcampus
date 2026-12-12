# SmartCampus · ENSA Khouribga

La page publique `/` présente l’école et les formations. L’annuaire consultable provient des 65 fiches publiques de l’ENSAK relevées le 12 décembre 2026. Le fichier `frontend/src/faculty.json` est un instantané sans synchronisation automatique. Les fiches ne créent aucun compte utilisateur.

Accédez à l’espace personnel via `/campus`. Les liens directs `/emploi-du-temps`, `/notes`, `/absences`, `/salles` et `/reservations` fonctionnent après connexion selon le rôle.

Le portail React et Java 17 réunit emploi du temps, appel, réservations et tableaux de bord. Les séances de démonstration se répètent chaque semaine, sans calendrier de vacances. Les comptes et affectations sont fictifs. Consultez les [horaires officiels](http://ensak.usms.ac.ma/ensak/emplois-du-temps/), le [cycle ingénieur](http://ensak.usms.ac.ma/ensak/cycle-ingenieur/) et l’[annuaire](http://ensak.usms.ac.ma/ensak/professeurs-ensak-2/).

Après application de docker/rooms.sql, GET /api/v1/week/0 affiche la semaine courante. Utilisez -1 pour la précédente. La table inscriptions détermine les étudiants inscrits à chaque cours. Une séance sans groupe (NULL) concerne tous les inscrits du cours. Une séance avec groupe est réservée aux inscrits de ce groupe. Les professeurs ouvrent la feuille d’appel de leurs séances commencées et chaque sélection est enregistrée immédiatement via POST /api/v1/attendance. Les étudiants voient uniquement leur statut. Les administrateurs consultent le planning général.

Dans **Gérer les notes**, le professeur sélectionne un cours, saisit CC, TP, examen et finale sur 20, puis enregistre chaque étudiant. La finale est saisie manuellement. **Absences** ouvre les feuilles d’appel par semaine. **Mes notes et absences** présente à l’étudiant ses notes et les absences cumulées par cours, sans filtre de semestre.

Les contrôleurs Java dans `controllers/` exposent GET et POST `/api/v1/grades` (champs course, student, cc, tp, exam, result), GET `/api/v1/week/{offset}` et POST `/api/v1/attendance`. Les écritures nécessitent une session professeur et l’en-tête `X-SmartCampus: 1`.

Sur une base de démonstration isolée, lancez `node tests/attendance.mjs` pour vérifier les droits et les corrections. Le test modifie la présence d’un compte fictif la semaine précédente.

## Démonstration avec Docker Compose

Depuis la racine du dépôt, avec Docker et Compose v2 récents, lancez la commande suivante.

```sh
docker compose up -d --build --wait --wait-timeout 150
```

Ouvrez [SmartCampus](http://localhost:8080/). Sur une base initialisée avec les données de démonstration, utilisez `etudiant@usms.ac.ma` et le mot de passe `Passw0rd!2026`.

1. Sélectionnez demain, puis filtrez les salles par capacité et par équipement.
2. Choisissez une heure et confirmez la réservation.
3. Dans une fenêtre privée, connectez-vous avec `prof.ahmed@usms.ac.ma` et le même mot de passe. Le créneau a disparu pour cette salle.
4. Revenez au premier compte et annulez depuis **Mes réservations**. Actualisez le second navigateur pour retrouver le créneau.
5. Le lien **Tableau de bord** ouvre la page du rôle connecté. **Salles** ramène au planning.

PostgreSQL conserve ses données dans le volume `postgres_data`. Au premier démarrage, `docker/init.sql` installe le schéma universitaire et les exemples. Le service ponctuel `migrate` applique ensuite `docker/rooms.sql`, y compris sur une base SmartCampus existante. Sa sortie avec le code 0 est normale. Pour arrêter sans supprimer les données, utilisez `docker compose down`.

## Architecture et règles

- **React et Vite** dans `frontend/` gèrent la connexion, les filtres, la confirmation et les réservations personnelles.
- **Java 17, HttpServer et JDBC** dans `src/main/java/ma/ensa/smartcampus/` gèrent les sessions, les rôles et les requêtes. Le paquet `rooms` sépare le contrat HTTP, les règles horaires et les accès SQL.
- **PostgreSQL** impose deux contraintes uniques pour un même jour et une même heure. Une salle ne peut recevoir qu’une réservation et un utilisateur ne peut occuper qu’une salle.
- Les six espaces d’étude sont distincts des salles de cours. Les trois rôles peuvent réserver pour leur propre compte, de 8 h à 18 h par tranches d’une heure, aujourd’hui et les six jours suivants, selon l’heure de Casablanca. Seul le propriétaire peut annuler avant le début du créneau.

| Requête | Résultat |
| --- | --- |
| `POST /login` | Formulaire URL-encodé avec email et password. Avec l’en-tête `X-SmartCampus: 1`, renvoie 204 et un cookie de session, 401 ou 503. |
| `GET /api/v1/rooms` | Horloge du campus, profil, catalogue et créneaux occupés. Seul le propriétaire voit son identifiant de réservation. |
| `POST /api/v1/bookings` | JSON avec room (entier), day (AAAA-MM-JJ) et hour (entier). Renvoie 201, 400 ou 409 en cas de conflit. |
| `DELETE /api/v1/bookings/{id}` | Annulation, 200 ou 404. |
| `GET /logout` | Invalidation de la session et redirection vers la connexion historique. |
| `GET /health` et `GET /ready` | Processus actif et accès aux tables de réservation, respectivement. |

Les écritures sur les réservations exigent le cookie de session et l’en-tête `X-SmartCampus: 1`. L’interface relit les disponibilités chaque minute. Le serveur tranche les conflits au moment de l’écriture.

## Développement et tests

Prérequis locaux pour la compilation complète — JDK 17 ou 21, Maven 3.9, Node 22.12+ et PostgreSQL. Les commandes suivantes utilisent Compose uniquement pour préparer PostgreSQL sur le port hôte 5433.

```sh
docker compose up -d --wait postgres
docker compose run --rm migrate
npm --prefix frontend ci
npm --prefix frontend test
npm --prefix frontend run build
mvn clean verify
java -jar target/smartcampus.jar
```

Sans Compose, créez une base vide et appliquez dans l’ordre `docker/init.sql` puis `docker/rooms.sql` avec psql. Renseignez ensemble `DB_URL` (URL JDBC), `DB_USER` et `DB_PASSWORD` dans l’environnement Java. Par défaut, Java utilise la base locale smartcampus et les valeurs de démonstration. Si 5432 est déjà occupé par votre installation, utilisez directement celle-ci ou adaptez le port publié et l’URL JDBC.

Pour le rechargement à chaud, gardez Java sur 8080 et lancez `npm --prefix frontend run dev` dans un autre terminal. Vite relaie les requêtes vers Java. Sans compilation React, le JAR seul redirige vers la connexion historique.

Sur une **base de démonstration isolée** et avec le JAR complet lancé, exécutez `node tests/rooms.mjs`. Ce test crée puis annule une réservation pour demain à 10 h et vérifie le comportement de deux utilisateurs concurrents. Le serveur cible par défaut est http://127.0.0.1:8080 et peut être changé avec `TEST_URL`.

## Livraison

Le Dockerfile exécute les tests React et Java et embarque le bundle web et le pilote JDBC dans un JAR. Jenkins construit une image par numéro de build, déploie avec Compose, vérifie l’accueil et la disponibilité de la base, puis archive le JAR de l’image.

Le [guide Kubernetes et Terraform](k8s/README.md) décrit les deux méthodes de déploiement sur un cluster existant.

**Limites de la démonstration** — les comptes fournis utilisent encore des mots de passe en clair. Gardez cette installation sur un environnement de test isolé. Les sessions expirent après quatre heures et disparaissent au redémarrage du serveur. Avant toute exposition publique, migrez les mots de passe vers des empreintes adaptées, retirez les comptes de démonstration et activez HTTPS avec `COOKIE_SECURE=true`.
