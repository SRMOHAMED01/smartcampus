# SmartCampus — Gestion pédagogique et réservation de salles à l’ENSA Khouribga

[Guide de lancement](../README.md) · [Contrats API et autorisations](api-verification.md) · [Infrastructure](../k8s/README.md)

## Résumé pour le rapport

SmartCampus est une application web universitaire qui réunit les informations publiques de l’école et trois espaces de travail. L’étudiant suit sa scolarité, le professeur organise ses enseignements et l’administration gère les ressources partagées. La réservation de salles illustre la coordination entre ces acteurs. Une demande précise le créneau, le groupe et les équipements nécessaires. Avant de l’approuver, le serveur vérifie de nouveau les disponibilités, car un cours, un examen ou une autre réservation peut avoir modifié le planning. Une notification informe le demandeur de la décision.

Le prototype combine une interface React, une API REST Spring Boot et une base PostgreSQL. Les essais portent sur les autorisations, les parcours par rôle et la cohérence des réservations concurrentes. L’évaluation repose sur des données de démonstration. Le gain de temps pour les usagers reste à mesurer en conditions réelles.

**Mots-clés** — système d’information universitaire, gestion pédagogique, réservation, contrôle d’accès, concurrence, PostgreSQL.

## 1. Contexte et problématique

Un créneau affiché libre à 9 h peut être occupé lorsque l’administration examine la demande à 10 h. Un document pédagogique peut concerner un seul cours et une note doit rester privée avant sa publication. Ces situations posent une même question de conception.

> Comment partager les informations utiles aux différents acteurs tout en préservant la confidentialité des dossiers et la cohérence du planning ?

Le projet poursuit trois objectifs vérifiables. Chaque utilisateur doit retrouver les actions de son rôle, le serveur doit contrôler les accès même par URL directe et deux demandes incompatibles ne doivent pas aboutir à deux approbations.

## 2. Besoins fonctionnels

| Acteur | Besoin | Résultat observable |
| --- | --- | --- |
| Visiteur | Découvrir l’école | Accueil, avis datés, agenda, indicateurs, annuaire, clubs et partenaires avant connexion |
| Étudiant | Préparer sa semaine | Planning, examens, supports des cours suivis et notes publiées |
| Étudiant | Expliquer une absence | Dépôt d’un PDF, JPEG ou PNG lié à une séance et suivi de la décision |
| Professeur | Suivre ses groupes | Appel, examen des justificatifs, supports, saisie, correction et publication des résultats |
| Étudiant ou professeur | Réunir un groupe | Recherche de salle, capacité, matériel, demande et historique personnel |
| Administrateur | Coordonner le campus | Comptes, groupes, filières, cours, examens, réunions, annonces, inventaires et décisions de réservation |
| Administrateur | Contrôler les opérations | Paramètres, prévisualisation CSV et journal d’audit |

### Périmètre de la maquette

Les six filières présentées sont le génie électrique, le génie industriel, la cybersécurité, le génie informatique, le management et la gouvernance des systèmes d’information ainsi que le génie des procédés et les énergies renouvelables. La maquette rattache le logiciel et les systèmes autonomes au génie informatique et présente deux options, cloud et sécurité ou développement web. Cette organisation doit être validée par l’établissement avant diffusion institutionnelle.

Le [catalogue des salles](../README.md#salles-du-campus) distingue les espaces réservables des bureaux administratifs. La recherche par bloc C inclut Info1 et Info2 même si leurs noms ne commencent pas par C. La liste affichée dépend ensuite de la disponibilité et des filtres.

## 3. Conception des données

Le schéma suivant montre les principales relations fonctionnelles. Les tables techniques et les colonnes secondaires sont omises.

```mermaid
erDiagram
    USERS ||--o{ INSCRIPTIONS : etudiant
    COURS ||--o{ INSCRIPTIONS : accueille
    USERS ||--o{ COURS : enseigne
    COURS ||--o{ COURSE_MATERIALS : contient
    COURS ||--o{ EMPLOI_DU_TEMPS : planifie
    EMPLOI_DU_TEMPS ||--o{ ATTENDANCE : seance
    USERS ||--o{ ATTENDANCE : presence
    USERS ||--o{ ABSENCE_JUSTIFICATIONS : depose
    USERS ||--o{ ROOM_BOOKINGS : demande
    STUDY_ROOMS ||--o{ ROOM_BOOKINGS : concerne
    STUDY_ROOMS ||--o{ ROOM_EQUIPMENT : possede
    EQUIPMENT_TYPES ||--o{ ROOM_EQUIPMENT : reference
    USERS ||--o{ NOTIFICATION : recoit
```

Une réservation référence l’identifiant de la salle. Les plannings, examens et réunions utilisent son nom. La [migration des salles](../src/main/resources/db/changelog/numbered-classrooms.sql) conserve les identifiants existants et adapte aussi les libellés. Une évolution possible serait de référencer la salle par identifiant dans tous les plannings afin de simplifier les prochains renommages.

## 4. Étude de cas — réserver Info1

Deux groupes veulent occuper Info1 sur le même créneau. Les demandes peuvent coexister tant que la décision est en attente.

```mermaid
sequenceDiagram
    actor E as Étudiant
    participant API as Spring Boot
    participant DB as PostgreSQL
    actor A as Administration
    E->>API: Recherche du bloc C et choix du créneau
    API->>DB: Consultation du planning et des équipements
    API-->>E: Calendrier des salles
    E->>API: POST /api/v1/bookings
    API->>DB: Enregistrement PENDING
    A->>API: Approbation de la demande
    API->>DB: Verrouillage et nouvelle vérification
    alt Créneau libre et conditions remplies
        API->>DB: APPROVED et notification
        API-->>A: Approbation confirmée
    else Conflit de planning
        API-->>A: HTTP 409, approbation impossible
    end
    E->>API: GET /api/v1/bookings/mine
    API-->>E: Historique personnel
```

Le [service d’approbation](../src/main/java/ma/ensa/smartcampus/services/impl/RoomAdminServiceImpl.java) verrouille la demande, la salle et le demandeur dans une transaction. Il vérifie le statut, les horaires, la capacité, les chevauchements et les équipements. Si une autre approbation occupe déjà le créneau, le serveur signale le conflit. Le gestionnaire peut ensuite refuser explicitement la demande restante. Cette distinction explique pourquoi une erreur de conflit et une décision de refus sont deux événements différents.

## 5. Architecture, sécurité et livraison

Le [schéma d’architecture](../README.md#architecture) distingue deux modes d’exécution. Vite relaie les appels vers Spring pendant le développement. En livraison, le JAR peut servir directement l’interface compilée.

| Choix | Raison et conséquence |
| --- | --- |
| React et Vite | Les composants partagent les appels HTTP, la navigation et les états de chargement. |
| Spring Boot et Spring Security | Les règles d’accès s’appliquent côté serveur. Le rôle choisi à la connexion ne confère aucun droit supplémentaire. |
| Sessions JDBC et CSRF | Le navigateur conserve le cookie de session. Les mutations exigent un jeton. La vérification de version permet de révoquer les anciennes sessions. |
| PostgreSQL, JPA et JDBC | Les transactions coordonnent les écritures concurrentes. Les dépôts portent les requêtes. |
| Flyway et Liquibase | Le schéma initial et les évolutions sont versionnés. Une migration déjà appliquée reste inchangée. |
| Docker Compose et Jenkins | Compose prépare l’environnement local. Le pipeline décrit la construction et la livraison. Le dépôt propose aussi un parcours Kubernetes, Ansible et Terraform. |

## 6. Validation et limites

| Hypothèse à vérifier | Expérience reproductible | Critère de réussite |
| --- | --- | --- |
| Le visiteur peut ouvrir la connexion | Comparer session et notifications sans cookie | 200 avec authenticated=false puis 401 |
| La recherche respecte les blocs | Saisir C, A et cybersecurite dans le test frontend | Les deux salles Info sont en C, les amphis ne sont pas en A |
| Les rôles restent isolés | Exécuter [api-routes.mjs](../tests/api-routes.mjs) sur 8080 puis 5173 | Mêmes réponses directes et via Vite, refus des accès interdits |
| Une salle ne peut être approuvée deux fois | Lancer [rooms.mjs](../tests/rooms.mjs) sur une base isolée | Une seule approbation et un conflit 409 |
| Les notes et présences restent cohérentes | Examiner [attendance.mjs](../tests/attendance.mjs) et rejouer sur une base de test | Assertions du scénario satisfaites |

Conserver dans le rapport la version Git, la date, les résultats réellement obtenus et les captures anonymisées. Les tests fonctionnels ne mesurent ni la charge maximale ni la satisfaction des utilisateurs. Avant une mise en service, valider les données avec l’école, remplacer les comptes publics, organiser les sauvegardes et tester la restauration. Une étude pilote pourrait comparer le délai médian entre demande et décision ainsi que le taux de demandes nécessitant une correction.

## 7. Proposition de soutenance en dix minutes

| Durée | Diapositive | Visuel et message |
| --- | --- | --- |
| 0 min 45 | 1. Le problème | Deux groupes demandent Info1. Qui peut confirmer la disponibilité ? |
| 1 min | 2. Les utilisateurs | Trois espaces de travail. Montrer une action propre à chacun. |
| 1 min | 3. Le parcours pédagogique | Illustrer la publication d’une note et sa consultation par l’étudiant. |
| 1 min 15 | 4. L’architecture | Suivre une requête depuis React jusqu’à PostgreSQL et expliquer les contrôles. |
| 1 min | 5. Les données | Relier utilisateur, réservation, salle et équipement dans le diagramme. |
| 2 min 30 | 6. Démonstration | Rechercher C, demander Info1, approuver et consulter la notification. |
| 1 min 30 | 7. La preuve | Montrer le test de concurrence et expliquer le statut 409. |
| 1 min | 8. Conclusion | Revenir au problème initial, exposer les limites et présenter l’étude pilote. |

**Préparation de la démonstration.** Utiliser deux profils de navigateur séparés pour éviter le partage du cookie. Ouvrir les comptes étudiant et administrateur indiqués dans le README. Choisir un jour ouvré et une heure future libre. Si Info1 est occupée, sélectionner Info2. Préparer des captures de secours du calendrier, de la décision et de l’historique.

**Conclusion proposée.** SmartCampus montre comment un portail universitaire peut coordonner une demande entre plusieurs acteurs tout en préservant les droits de chacun. La réservation illustre le point essentiel du projet. La disponibilité affichée aide au choix du créneau, mais la décision finale repose sur une vérification transactionnelle. Une expérimentation sur le terrain permettrait maintenant d’évaluer l’utilité du portail et la qualité des données.
