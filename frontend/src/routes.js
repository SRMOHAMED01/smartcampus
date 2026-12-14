export const routes = {
  dashboard: '/campus',
  week: '/emploi-du-temps',
  attendance: '/absences',
  grades: '/notes',
  rooms: '/salles',
  mine: '/reservations',
}

const legacy = new Map([
  ['#notes', 'grades'],
  ['#absences', 'attendance'],
])

export function isPublicPage({ pathname, hash }) {
  return (pathname === '/' || pathname === '/index.html') && !legacy.has(hash)
}

export function resolvePage({ pathname, hash }, role) {
  const path = pathname.replace(/\/$/, '')
  const page = legacy.get(hash) || Object.keys(routes).find((key) => routes[key] === path)
  if (page === 'attendance' && role !== 'PROFESSEUR') return 'week'
  if (page === 'grades' && role === 'ADMINISTRATEUR') return 'week'
  return page || 'dashboard'
}
