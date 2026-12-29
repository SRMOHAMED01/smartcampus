import { routes } from '../routes.js'
import { normalize } from './format.js'

const topics = {
  login: ['Connexion', 'Comment me connecter ?', 'Choisissez votre profil, puis saisissez votre adresse universitaire et votre mot de passe. En cas de perte du mot de passe, contactez l’administration.', '/connexion', 'login connecter accès compte mot passe oublié'],
  programs: ['Formations', 'Quelles filières propose l’école ?', 'Consultez le cycle ingénieur pour découvrir les filières et leurs spécialités.', '/#formations', 'filière études admission cursus ingénieur'],
  staff: ['Professeurs', 'Comment trouver un professeur ?', 'Recherchez son nom dans l’annuaire ou sélectionnez son département.', '/#professeurs', 'prof enseignant annuaire département'],
  news: ['Actualités', 'Où lire les avis de l’école ?', 'La rubrique Actualités rassemble les avis et les événements du campus.', '/#actualites', 'événement news avis concours'],
  clubs: ['Clubs', 'Quels clubs puis-je rejoindre ?', 'Découvrez les associations et leurs activités dans la rubrique Clubs.', '/#clubs', 'association activités vie étudiante'],
  contact: ['Contact', 'Comment contacter l’ENSA ?', 'Écrivez à contact.ensak@usms.ma ou consultez les coordonnées de l’école en bas de la page d’accueil.', '/#contact', 'contacter téléphone adresse email aide'],
  week: ['Emploi du temps', 'Où consulter mon planning ?', 'Choisissez une semaine et filtrez par jour, cours ou salle. Les exports PDF et CSV reprennent les séances affichées.', routes.week, 'planning horaire calendrier séance edt semaine'],
  rooms: ['Réserver une salle', 'Comment réserver une salle ?', 'Choisissez un jour ouvré entre 8 h et 18 h, indiquez le nombre de participants et les équipements, puis sélectionnez un créneau. Précisez le but de la réservation avant de l’envoyer à l’administration.', routes.rooms, 'réservation réserver matériel équipement créneau'],
  mine: ['Mes réservations', 'Comment suivre ou annuler ma demande ?', 'Consultez le statut dans Mes réservations. Si l’action Annuler est disponible, sélectionnez-la puis confirmez.', routes.mine, 'annuler annulation suivre statut demande historique'],
  exams: ['Examens', 'Où voir les dates des examens ?', 'Filtrez les épreuves par période ou recherchez une matière pour retrouver son horaire et sa salle.', routes.exams, 'épreuve partiel examen'],
  grades: ['Mes notes', 'Où consulter mes notes ?', 'Ouvrez Mes notes pour consulter les résultats disponibles. En cas d’erreur, contactez votre enseignant.', routes.grades, 'note résultat moyenne'],
  absence: ['Justifier une absence', 'Comment justifier une absence ?', 'Dans Mes absences, repérez la séance concernée et joignez un fichier PDF, JPG ou PNG. Suivez ensuite la décision dans Justificatifs.', routes.attendance, 'absence absent justificatif certificat absences'],
  materials: ['Supports de cours', 'Où trouver les supports de cours ?', 'Choisissez votre module dans Supports de cours pour consulter les documents publiés par votre enseignant.', routes.materials, 'support document télécharger polycopié cours'],
  password: ['Mot de passe', 'Comment changer mon mot de passe ?', 'Dans Mon profil, choisissez « Changer mon mot de passe ». Reconnectez-vous ensuite sur vos appareils.', routes.profile, 'profil sécurité compte modifier mdp'],
  call: ['Faire l’appel', 'Comment saisir les présences ?', 'Dans Absences, ouvrez la séance dès son début. Renseignez les statuts ou importez la feuille CSV de cette séance après vérification.', routes.attendance, 'appel présence absent import absence'],
  publish: ['Publier un cours', 'Comment ajouter un support ?', 'Ouvrez Supports de cours, sélectionnez le module concerné et ajoutez votre document.', routes.materials, 'document déposer support fichier'],
  grading: ['Saisir les notes', 'Comment gérer les notes ?', 'Ouvrez Gérer les notes et retrouvez les étudiants du cours concerné pour renseigner leurs résultats.', routes.grades, 'note résultat moyenne'],
  review: ['Demandes de salles', 'Comment traiter une réservation ?', 'Filtrez les demandes en attente. Vérifiez le motif, les horaires et les quantités demandées. Approuvez la demande ou indiquez un motif de refus.', routes.roomBookings, 'réserver réservation refuser approuver demande salle'],
  gear: ['Équipements', 'Comment modifier le matériel d’une salle ?', 'Dans Salles, choisissez Inventaire et ajustez les quantités. Pour ajouter un type de matériel, sélectionnez la rubrique Équipements.', routes.students + '#rooms', 'inventaire équipement matériel quantité'],
  accounts: ['Comptes', 'Comment gérer les utilisateurs ?', 'Choisissez un utilisateur pour modifier son dossier, réinitialiser son mot de passe ou gérer son accès.', routes.students + '#users', 'compte utilisateur inscription réinitialiser'],
  notices: ['Annonces', 'Comment publier une annonce ?', 'Cliquez sur Nouvelle annonce, renseignez le titre et le contenu, puis choisissez le public avant de confirmer.', routes.announcements, 'annonce publication publier'],
  meetings: ['Réunions', 'Comment planifier une réunion ?', 'Ouvrez Réunions, choisissez Ajouter puis précisez les participants, la date, les horaires et la salle.', routes.meetings, 'réunion organiser'],
  proofs: ['Justificatifs', 'Comment examiner un justificatif ?', 'Consultez le document joint à la demande avant de l’accepter ou de le refuser.', routes.attendance, 'absence justificatif valider'],
}

const menus = {
  public: ['login','programs','staff','news','clubs','contact'],
  ETUDIANT: ['rooms','absence','week','grades','materials','exams','mine','password','contact'],
  PROFESSEUR: ['call','grading','publish','proofs','week','rooms','mine','password','contact'],
  ADMINISTRATEUR: ['review','gear','accounts','notices','meetings','proofs','week','password','contact'],
}

export function questions(role) {
  return (menus[role] || menus.public).map(key => {
    const [label, question, answer, href, keywords] = topics[key]
    return { key, label, question, answer, href, keywords }
  })
}

const words = text => normalize(text).match(/[a-z0-9]{3,}/g) || []
export function matchQuestion(menu, text) {
  const terms = new Set(words(text).filter(term =>
    !['les','des','une','mon','mes','son','comment','pour','dans','sur','est','que','qui','puis','avec','faire','voir','avoir','peux','vous','quel','quelle'].includes(term)))
  let best, score = 0
  for (const topic of menu) {
    const vocabulary = new Set(words(topic.label + ' ' + topic.keywords))
    const points = [...terms].reduce((sum, term) => sum + (vocabulary.has(term) ? (['reservation','salle'].includes(term) ? 1 : term.length) : 0), 0)
    if (points > score) { best = topic; score = points }
  }
  return best
}
