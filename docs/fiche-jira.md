# SmartCampus · Fiche de préparation Jira
Projet SC · Scrum · 3 sprints proposés de 2 semaines · 18 stories · 45 points

Objectif du lot — gérer les indisponibilités de salles, améliorer le suivi pédagogique et mesurer les réservations. Chaque membre prend 5 points par sprint. Estimations à valider ensemble, sans conversion automatique en heures.

## Préparation
- Comparer d’abord les tickets SC-15, SC-16, SC-21 à SC-23 et SC-31 à SC-33 avec le code. Le backlog historique les indique à faire alors que les parcours existent. Vérifier avant de clôturer.
- Réutiliser AUTH, ROOM et BOOK. Rechercher ou créer SCOLARITE, SUPPORTS, PILOTAGE et QUALITE.
- Importer [le CSV](smartcampus-jira.csv) en UTF-8, séparateur virgule. Mapper Summary et Description puis les types, priorités et points selon les champs disponibles. Vérifier l’aperçu avant validation.
- Les références PLAN sont locales. Les noms, sprints et codes d’épopées sont indicatifs. Associer les comptes Jira, les sprints et les parents réels puis relier les dépendances avec « est bloqué par ». Ne pas utiliser PLAN comme clé Jira.
- Flux proposé — À faire → En cours → En revue → Terminé. Chaque ticket est relu par un autre membre. Pour terminer, valider les critères, les accès, les tests et joindre une preuve à la carte avec le lien du commit.

## Sprint 1 — Accès et disponibilité des salles

### PLAN-01 · Récupérer mon accès par e-mail

AUTH · Mohamed Serrar · 3 points · Haute

En tant qu’étudiant, je souhaite récupérer mon accès par e-mail pour retrouver mon compte.

**Critères d’acceptation**

La réponse ne révèle pas si le compte existe. Le lien expire après 15 minutes et ne fonctionne qu’une fois.

### PLAN-02 · Trouver un créneau de remplacement

BOOK · Mohamed Mabrouk · 3 points · Haute

En tant qu’étudiant, je souhaite trouver un créneau de remplacement pour éviter de recommencer ma recherche.

**Critères d’acceptation**

Si Info1 est occupée, proposer trois créneaux libres au maximum en conservant capacité et équipements. Signaler clairement l’absence de solution.

### PLAN-03 · Bloquer une salle en maintenance

ROOM · Ilas Sajil · 3 points · Haute

En tant qu’administrateur, je souhaite bloquer une salle en maintenance pour éviter des réservations impossibles.

**Critères d’acceptation**

Une fermeture datée empêche toute nouvelle demande ou approbation sur la période. Les réservations existantes sont signalées.

### PLAN-04 · Consulter et fermer mes sessions actives

AUTH · Mohamed Serrar · 2 points · Moyenne

En tant qu’utilisateur, je souhaite consulter et fermer mes sessions actives pour contrôler mes accès.

**Critères d’acceptation**

Deux connexions sont visibles. Fermer la seconde invalide son prochain accès privé sans fermer la première.

### PLAN-05 · Enregistrer mes salles favorites

ROOM · Mohamed Mabrouk · 2 points · Moyenne

En tant qu’étudiant, je souhaite enregistrer mes salles favorites pour retrouver rapidement mes salles.

**Critères d’acceptation**

Une étoile ajoute ou retire Info1. Le choix persiste après reconnexion et reste privé.

### PLAN-06 · Consulter les demandes affectées par une fermeture

BOOK · Ilas Sajil · 2 points · Haute

En tant qu’administrateur, je souhaite consulter les demandes affectées par une fermeture pour prévenir les groupes concernés.

**Critères d’acceptation**

La liste ne contient que les créneaux qui chevauchent la fermeture. Chaque demandeur reçoit une seule notification par fermeture.

Dépend de PLAN-03

## Sprint 2 — Suivi pédagogique

### PLAN-07 · Exporter mon emploi du temps au format ICS

SCOLARITE · Mohamed Serrar · 3 points · Moyenne

En tant qu’étudiant, je souhaite exporter mon emploi du temps au format ICS pour le consulter dans mon calendrier.

**Critères d’acceptation**

Le fichier de la semaine s’importe avec les horaires de Casablanca et exclut les autres groupes.

### PLAN-08 · Classer mes documents par type

SUPPORTS · Mohamed Mabrouk · 3 points · Moyenne

En tant que professeur, je souhaite classer mes documents par type pour faciliter la recherche des étudiants.

**Critères d’acceptation**

Cours, TD, TP et corrigé sont filtrables. Les anciens fichiers restent accessibles sous Autres. Seul le professeur responsable modifie le classement.

### PLAN-09 · Déposer une réclamation sur une note publiée

SCOLARITE · Ilas Sajil · 3 points · Haute

En tant qu’étudiant, je souhaite déposer une réclamation sur une note publiée pour demander une vérification.

**Critères d’acceptation**

Une seule réclamation ouverte est autorisée par note. Une note non publiée ou appartenant à autrui est refusée.

### PLAN-10 · Recevoir une alerte lors du dépôt d’un support

SUPPORTS · Mohamed Serrar · 2 points · Moyenne

En tant qu’étudiant, je souhaite recevoir une alerte lors du dépôt d’un support pour accéder au document depuis la notification.

**Critères d’acceptation**

Seuls les inscrits reçoivent une alerte. Le lien ouvre la matière concernée et les droits sont revérifiés.

### PLAN-11 · Suivre mes réclamations

SCOLARITE · Mohamed Mabrouk · 2 points · Moyenne

En tant qu’étudiant, je souhaite suivre mes réclamations pour connaître la réponse du professeur.

**Critères d’acceptation**

La liste personnelle affiche matière, date, statut et réponse. Une liste vide affiche une explication.

Dépend de PLAN-09

### PLAN-12 · Répondre aux réclamations de mes cours

SCOLARITE · Ilas Sajil · 2 points · Haute

En tant que professeur, je souhaite répondre aux réclamations de mes cours pour expliquer ma décision.

**Critères d’acceptation**

Un autre enseignant ne peut pas répondre. La réponse clôt la demande, avertit l’étudiant et ne modifie pas directement la note.

Dépend de PLAN-09

## Sprint 3 — Pilotage et fiabilité

### PLAN-13 · Automatiser les tests de navigation dans Jenkins

QUALITE · Mohamed Serrar · 3 points · Haute

En tant que membre de l’équipe technique, je souhaite automatiser les tests de navigation dans Jenkins pour détecter les régressions avant livraison.

**Critères d’acceptation**

Le pipeline teste les routes et les trois rôles sur une base isolée. Une route cassée fait échouer le contrôle et le rapport est archivé.

### PLAN-14 · Visualiser le taux de réservation par bloc

PILOTAGE · Mohamed Mabrouk · 3 points · Moyenne

En tant qu’administrateur, je souhaite visualiser le taux de réservation par bloc pour repérer les salles très demandées.

**Critères d’acceptation**

Le graphique filtre par semaine et bloc. Il affiche les heures approuvées divisées par les heures réservables. Une période sans disponibilité affiche Non applicable.

Dépend de PLAN-15

### PLAN-15 · Obtenir les statistiques de réservation

PILOTAGE · Ilas Sajil · 3 points · Moyenne

En tant qu’administrateur, je souhaite obtenir les statistiques de réservation pour comparer les blocs sur une même période.

**Critères d’acceptation**

Pour 4 heures approuvées sur 20 réservables, le résultat vaut 20 %. Les annulations, refus et périodes fermées sont exclus. Accès administrateur uniquement.

Dépend de PLAN-03

### PLAN-16 · Tester la restauration PostgreSQL

QUALITE · Mohamed Serrar · 2 points · Moyenne

En tant que membre de l’équipe technique, je souhaite tester la restauration PostgreSQL pour vérifier la récupération des données.

**Critères d’acceptation**

Restaurer une sauvegarde de démonstration dans une base isolée. Comparer les effectifs et réservations, vérifier la disponibilité et documenter la durée.

### PLAN-17 · Naviguer au clavier dans les formulaires

QUALITE · Mohamed Mabrouk · 2 points · Moyenne

En tant qu’utilisateur, je souhaite naviguer au clavier dans les formulaires pour utiliser le portail sans souris.

**Critères d’acceptation**

Connexion et réservation sont réalisables au clavier. Le focus est visible et revient au bouton après fermeture du dialogue.

### PLAN-18 · Exporter les statistiques en CSV

PILOTAGE · Ilas Sajil · 2 points · Moyenne

En tant qu’administrateur, je souhaite exporter les statistiques en CSV pour préparer le bilan hebdomadaire.

**Critères d’acceptation**

Le CSV contient période, bloc, salle et heures. Les totaux correspondent aux filtres du tableau et aucune identité étudiante ne figure dans le fichier.

Dépend de PLAN-15
