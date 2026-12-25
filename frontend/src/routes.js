export const routes = {
  dashboard: '/campus',
  week: '/emploi-du-temps',
  attendance: '/absences',
  grades: '/notes',
  rooms: '/salles',
  mine: '/reservations',
  exams: '/examens',
  students: '/etudiants',
  announcements: '/annonces',
  meetings: '/reunions',
  roomBookings: '/reservations-salles',
}

export function isPublicPage({ pathname, hash }) {
  return false
}

export function resolvePage({ pathname, hash }, role) {
  const path = pathname.replace(/\/$/, '')
  const page = Object.keys(routes).find((key) => routes[key] === path) || 'dashboard'

  const allowed = {
    ETUDIANT: ['dashboard', 'week', 'exams'],
    PROFESSEUR: ['dashboard', 'week', 'attendance', 'grades', 'rooms', 'mine'],
    ADMINISTRATEUR: ['dashboard', 'week', 'exams', 'students', 'announcements', 'meetings', 'roomBookings'],
  }
  return (allowed[role] || ['dashboard']).includes(page) ? page : 'dashboard'
}
