# Inventaire des contrôleurs et des appels React

Diagnostic au commit 7463f74. Les GET signalés, avec les comptes autorisés, répondaient déjà 200 sur le JAR local. Le 401 de session était réservé aux visiteurs. Le proxy Vite ciblait 127.0.0.1:8080 sans réécriture. Les empreintes du JAR lancé et du dernier build étaient identiques. Aucun conflit de mapping observé. Une URL WOFF2 absente renvoyait le HTML de Vite, contrairement aux trois fichiers référencés, valides sur les deux ports. Les URL fautives du navigateur initial ne sont pas connues.

Le conteneur arrêté smartcampus-api utilisait un ancien JAR à base de gestionnaires Java, sans les contrôleurs Spring actuels. Il ne servait pas le port 8080 lors du diagnostic. Pour actualiser des conteneurs existants, reconstruire et recréer les services avec `docker compose up -d --build --wait`. Redémarrer un ancien conteneur seul conserve son ancienne image.

## Vérifier la navigation

Avec les services démarrés, lancer `node tests/routing.mjs`. Le script vérifie les accès directs aux 15 chemins du portail avec et sans barre finale, les URL inconnues, les polices manquantes et les sondes. La variable `TEST_URL` sélectionne Spring (8080 par défaut), Vite (5173) ou Nginx (3000).

Les liens administratifs comme `/etudiants#courses` et `/etudiants#rooms` conservent la rubrique au rechargement. Un lien interdit au rôle connecté revient sur `/campus` sans conserver la page interdite dans l’historique courant. Les données de chaque rubrique restent soumises aux contrôles de Spring. Le test `python tests/browser-console.py` vérifie également la navigation arrière.

## Contrats HTTP

Préfixe `/api/v1/`. E = ETUDIANT, P = PROFESSEUR, A = ADMINISTRATEUR. La colonne React indique les consommateurs par module. Les lignes API seule ne nécessitent aucun appel du portail. Le nom de classe se termine par Controller. Toutes les mutations exigent le jeton CSRF.

| Méthode | Chemin Spring | Rôles | React | Contrôleur |
| --- | --- | --- | --- | --- |
| GET | `absences/justifications` | E P A | Dashboard, Justifications | AbsenceJustification |
| GET | `absences/justifications/{id}/file` | E P A | Justifications | AbsenceJustification |
| POST | `absences/justifications/{id}/decision` | P A | Justifications | AbsenceJustification |
| POST | `absences/justifications` | E | StudentAbsences | AbsenceJustification |
| GET | `week/{offset}` | E P A | Dashboard, Week | Academic |
| POST | `attendance` | P | Week | Academic |
| GET | `grades` | E P | Dashboard, Grades, StudentGrades | Academic |
| POST | `grades` | P | Grades | Academic |
| POST | `grades/publish/{course}/{student}` | P | Grades | Academic |
| POST | `grades/correct` | P | Grades | Academic |
| GET | `absences` | E | StudentAbsences | Academic |
| PUT | `account/password` | E P A | Profile | Account |
| GET | `admin/users` | A | Management | Admin |
| POST | `admin/users` | A | Management | Admin |
| PUT | `admin/users/{id}` | A | Management | Admin |
| POST | `admin/users/{id}/deactivate` | A | Management | Admin |
| POST | `admin/users/{id}/reactivate` | A | Management | Admin |
| POST | `admin/users/{id}/password/reset` | A | Management | Admin |
| GET | `admin/courses` | A | Management | Admin |
| POST | `admin/courses` | A | Management | Admin |
| PUT | `admin/courses/{id}` | A | Management | Admin |
| GET | `admin/rooms` | A | Management | Admin |
| POST | `admin/rooms` | A | Management | Admin |
| PUT | `admin/rooms/{id}` | A | Management | Admin |
| GET | `admin/settings` | A | Management | Admin |
| PUT | `admin/settings` | A | Management | Admin |
| GET | `admin/audit` | A | Management | Admin |
| POST | `admin/timetable` | A | Management | Admin |
| POST | `admin/exams` | A | Management | Admin |
| POST | `admin/announcements` | A | Management | Admin |
| POST | `admin/meetings` | A | Management | Admin |
| POST | `admin/academic-years` | A | Management | Admin |
| POST | `admin/semesters` | A | Management | Admin |
| POST | `admin/programs` | A | Management | Admin |
| POST | `admin/student-groups` | A | Management | Admin |
| GET | `session/bootstrap` | Public | Compatibilité, API seule | Auth |
| GET | `session` | Public, état seul si visiteur | Workspace | Auth |
| GET | `csrf` | Public | shared/api | Auth |
| GET | `admin/catalog/{key}` | A | Management | Catalog |
| PUT | `admin/catalog/{key}/{id}` | A | Management | Catalog |
| DELETE | `admin/catalog/{key}/{id}` | A | Management | Catalog |
| POST | `admin/equipment` | A | Management | Catalog |
| GET | `imports/{kind}/template` | P (grades, absences) ou A (autres) | CsvImport | Csv |
| POST | `imports/{kind}` | P (grades, absences) ou A (autres) | CsvImport | Csv |
| POST | `admin/users/import` | A | API seule | Csv |
| GET | `dashboard` | E P A | Dashboard, Exams, Materials | Dashboard |
| GET | `materials` | E P | Materials | Material |
| POST | `materials/{course}` | P | Materials | Material |
| GET | `materials/{id}` | E P | Materials | Material |
| GET | `notifications` | E P A | NotificationBell (?size=10) | Notification |
| GET | `notifications/unread-count` | E P A | NotificationBell | Notification |
| POST | `notifications/{id}/read` | E P A | NotificationBell | Notification |
| POST | `notifications/read-all` | E P A | NotificationBell | Notification |
| GET | `admin/room-bookings` | A | Admin, Dashboard (?status=PENDING) | RoomAdmin |
| POST | `admin/room-bookings/{bookingId}/approve` | A | Admin | RoomAdmin |
| POST | `admin/room-bookings/{bookingId}/reject` | A | Admin | RoomAdmin |
| POST | `admin/room-bookings/expire-pending` | A | API seule | RoomAdmin |
| GET | `equipment` | E P A | Admin, Rooms, Management | Room |
| GET | `admin/rooms/{id}/equipment` | A | Management | Room |
| PUT | `admin/rooms/{id}/equipment` | A | Management | Room |
| GET | `bookings/mine` | E P | Rooms | Room |
| GET | `rooms` | E P A | Workspace (E, P) | Room |
| POST | `bookings` | E P | Rooms | Room |
| DELETE | `bookings/{id}` | E P | Rooms | Room |

Les profils, notifications et historiques personnels utilisent l’identité de session. Pour les justificatifs, E voit ses propres dossiers, P ceux de ses cours et A l’ensemble. Les supports exigent une inscription ou la responsabilité du cours. Le catalogue utilise une liste de clés définie dans CatalogRepository. Management utilise les chemins dédiés pour les comptes, cours, salles, paramètres et audit, puis les chemins catalog pour les autres listes et les suppressions prises en charge.

| Hors préfixe | Accès | Utilisation |
| --- | --- | --- |
| POST /login, POST /logout | CSRF, identifiants pour la connexion | Login, Workspace |
| GET / et /index.html | Public | University |
| GET /login, /connexion, /campus, /emploi-du-temps, /examens, /absences, /notes, /salles, /reservations, /supports, /profil, /reservations-salles, /etudiants, /annonces, /reunions | Coquille publique, données protégées | WebController et routes.js |
| GET /health, /ready | Sondes | Exploitation |
| GET /swagger-ui/**, /swagger-ui.html, /v3/api-docs, /v3/api-docs/**, /v3/api-docs.yaml | A | Springdoc |
