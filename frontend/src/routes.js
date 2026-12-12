export const routes = {
  week: '/emploi-du-temps',
  attendance: '/absences',
  grades: '/notes',
  rooms: '/salles',
  mine: '/reservations',
}

export function resolvePage({ pathname, hash }, role) {
  const path = hash === '#notes' || hash === '#absences' ? '/' + hash.slice(1) : pathname
  const page = Object.keys(routes).find(key => routes[key] === path.replace(/\/$/, ''))
  if (page === 'attendance' && role !== 'PROFESSEUR') return 'week'
  if (page === 'grades' && role === 'ADMINISTRATEUR') return 'week'
  return page || 'week'
}
