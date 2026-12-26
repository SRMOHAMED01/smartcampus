export const routes = {
  materials: '/supports',
  profile: '/profil',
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
  return pathname === '/' || pathname === '/index.html'
}

export function resolvePage({ pathname, hash }, role) {
  const path = pathname.replace(/\/$/, '')
  const page = Object.keys(routes).find((key) => routes[key] === path) || 'dashboard'

  const allowed = {
    ETUDIANT: ['dashboard', 'week', 'exams', 'grades', 'attendance', 'rooms', 'mine', 'materials'],
    PROFESSEUR: ['dashboard', 'week', 'attendance', 'grades', 'rooms', 'mine', 'materials'],
    ADMINISTRATEUR: ['dashboard', 'week', 'exams', 'attendance', 'students', 'announcements', 'meetings', 'roomBookings'],
  }
  return (allowed[role] && [...allowed[role], 'profile'].includes(page)) ? page : 'dashboard'
}
