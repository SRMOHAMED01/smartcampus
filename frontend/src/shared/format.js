export const official = 'http://ensak.usms.ac.ma/ensak/'
export const normalize = (text) =>
  text
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
export const dateLabel = (day, options = { dateStyle: 'long' }) =>
  new Date(day + 'T12:00:00Z').toLocaleDateString('fr-FR', { ...options, timeZone: 'UTC' })
export const time = (hour) => String(hour).padStart(2, '0') + 'h00'
export const roles = {
  ETUDIANT: 'Étudiant',
  PROFESSEUR: 'Professeur',
  ADMINISTRATEUR: 'Administrateur',
}
export const initials = (name) =>
  name
    .trim()
    .split(/\s+/)
    .slice(0, 2)
    .map((word) => word[0])
    .join('')
    .toUpperCase()
