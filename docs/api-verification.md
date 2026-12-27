# Vérification des routes SmartCampus

Toutes les routes du tableau commencent par `/api/v1/`. Le proxy de `frontend/vite.config.js` envoie ce préfixe à `http://127.0.0.1:8080` sans réécriture. Les appels React passent par `shared/api.js` et les lectures récurrentes par `shared/useResource.js`. Les chemins des composants ci-dessous sont relatifs à `frontend/src/campus`.

| Appel | Composants | Contrôleur Spring | Autorisation |
|---|---|---|---|
| GET session/bootstrap | Compatibilité avec les anciennes versions | AuthController | Visiteur 204, profil connecté 200 |
| GET session | Workspace, tests HTTP | AuthController | Visiteur 200 sans profil, connecté 200 avec profil |
| GET notifications/unread-count et notifications?size=10 | NotificationBell | NotificationController | Tous les profils, liste ouverte à la demande |
| POST notifications/{id}/read et notifications/read-all | NotificationBell | NotificationController | Notifications du compte connecté |
| GET rooms | Workspace | RoomController | Trois rôles, le portail admin utilise admin/rooms |
| GET equipment | Rooms, Admin, Management | RoomController | Trois rôles, types de matériel des salles |
| GET bookings/mine | Rooms | RoomController | Étudiant et professeur, historique personnel |
| GET materials et materials/{id} | Materials | MaterialController | Étudiant inscrit ou professeur du cours |
| POST materials/{course} | Materials | MaterialController | Professeur du cours |
| GET absences | StudentAbsences | AcademicController | Étudiant |
| GET absences/justifications et absences/justifications/{id}/file | Justifications, Dashboard (liste) | AbsenceJustificationController | Selon le propriétaire, les cours enseignés ou la gestion administrative |
| POST absences/justifications | StudentAbsences | AbsenceJustificationController | Étudiant, multipart avec session, heldOn, reason facultatif et file |
| POST absences/justifications/{id}/decision | Justifications | AbsenceJustificationController | Professeur concerné ou administrateur |
| GET admin/room-bookings avec ou sans ?status=PENDING | Admin, Dashboard | RoomAdminController | Administrateur |
| GET admin/users | Management | AdminController | Administrateur |
| GET admin/catalog/announcements et admin/catalog/meetings | Management | CatalogController | Administrateur, clés définies par CatalogRepository |

Les mutations nécessitent le jeton CSRF. SecurityConfig, les annotations de méthodes et les services contrôlent les accès. Les clés variables du catalogue conservent leur format JSON dynamique pour les formulaires existants.

## Reproduire les vérifications

Utiliser une base de démonstration isolée. Les tests HTTP marquent les notifications comme lues et le scénario de réservation crée puis annule des demandes. Compiler le frontend avant Maven pour inclure les derniers fichiers dans le JAR. Après redémarrage de Spring et Vite, exécuter sous PowerShell la même suite sur les deux ports.

```powershell
$env:TEST_URL = 'http://127.0.0.1:8080'
node tests/api-routes.mjs
node tests/rooms.mjs
$env:TEST_URL = 'http://127.0.0.1:5173'
node tests/api-routes.mjs
```

Le test automatisé envoie un fichier invalide pour vérifier la validation sans créer de justificatif. Le 27 décembre 2026, deux envois supplémentaires de PNG valides avec des absences temporaires ont donné 200 sur les deux ports. Les données de ces deux envois ont ensuite été retirées.

Si une route manque, comparer les deux ports et contrôler le processus à l’écoute avec `Get-NetTCPConnection -LocalPort 8080 -State Listen`. Vérifier le JAR lancé et les chemins dans `/v3/api-docs` avec une session administrateur. Le démarrage vérifié ici a enregistré 72 mappings sans ambiguïté.

## Fichiers de cette intervention depuis 2358ef9

- `README.md`
- `docs/api-verification.md`
- `frontend/public/ingenierie.png`
- `frontend/src/campus/NotificationBell.jsx`
- `frontend/src/campus/Profile.jsx`
- `frontend/src/campus/Rooms.jsx`
- `frontend/src/campus/Workspace.jsx`
- `frontend/src/campus/portal.css`
- `frontend/src/public/Directory.jsx`
- `frontend/src/public/University.jsx`
- `frontend/src/public/contacts.json`
- `frontend/src/public/university.css`
- `frontend/src/shared/api.js`
- `frontend/src/shared/useResource.js`
- `frontend/test/api.test.js`
- `src/main/java/ma/ensa/smartcampus/controllers/AuthController.java`
- `src/main/java/ma/ensa/smartcampus/controllers/CatalogController.java`
- `src/main/java/ma/ensa/smartcampus/controllers/MaterialController.java`
- `src/main/java/ma/ensa/smartcampus/controllers/RoomController.java`
- `src/main/java/ma/ensa/smartcampus/dto/BookingHistoryResponse.java`
- `src/main/java/ma/ensa/smartcampus/dto/EquipmentResponse.java`
- `src/main/java/ma/ensa/smartcampus/dto/MaterialResponse.java`
- `src/main/java/ma/ensa/smartcampus/repositories/CatalogRepository.java`
- `src/main/java/ma/ensa/smartcampus/repositories/EquipmentRepository.java`
- `src/main/java/ma/ensa/smartcampus/repositories/MaterialRepository.java`
- `src/main/java/ma/ensa/smartcampus/repositories/RoomRepository.java`
- `src/main/java/ma/ensa/smartcampus/repositories/RoomScheduleRepository.java`
- `src/main/java/ma/ensa/smartcampus/security/SecurityConfig.java`
- `src/main/java/ma/ensa/smartcampus/services/CatalogService.java`
- `src/main/java/ma/ensa/smartcampus/services/CsvService.java`
- `src/main/java/ma/ensa/smartcampus/services/EquipmentService.java`
- `src/main/java/ma/ensa/smartcampus/services/MaterialService.java`
- `src/main/java/ma/ensa/smartcampus/services/RoomService.java`
- `src/main/java/ma/ensa/smartcampus/services/impl/RoomServiceImpl.java`
- `src/main/resources/db/changelog/campus-management.xml`
- `src/main/resources/db/changelog/ensak-rooms.sql`
- `src/test/java/ma/ensa/smartcampus/SecurityTest.java`
- `tests/api-routes.mjs`
- `tests/rooms.mjs`
