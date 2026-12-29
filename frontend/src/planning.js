import { normalize } from './shared/format.js'

export function calendar(now, days) {
  const date = new Date(now.slice(0, 10) + 'T12:00:00Z')
  return Array.from({ length: days }, () => {
    const day = date.toISOString().slice(0, 10)
    date.setUTCDate(date.getUTCDate() + 1)
    return day
  })
}

export function bookingWeek({ now, days, close }, selected) {
  const today = now.slice(0, 10)
  const range = calendar(now, days)
  const first = range.find(d => bookingDay(d) && (d !== today || now.slice(11, 16) < clockTime(close)))
  const last = range.filter(bookingDay).at(-1)
  const day = selected >= first && selected <= last && bookingDay(selected) ? selected : first
  if (!day) return null
  const dates = calendar(weekStart(day, 0), 5)
  function adjacent(offset) {
    const week = calendar(weekStart(day, offset), 5)
    const target = week[dates.indexOf(day)]
    return target >= first && target <= last ? target : week.find(d => d >= first && d <= last)
  }
  return { day, dates, first, last, previous: adjacent(-1), next: adjacent(1) }
}

export function bookingDay(day) {
  const weekday = new Date(day + 'T12:00:00Z').getUTCDay()
  return weekday >= 1 && weekday <= 5
}

export function available(data, day, room) {
  return Array.from({ length: data.close - data.open }, (_, i) => data.open + i).filter(hour =>
    intervalAvailable(data,day,room,clockTime(hour),clockTime(hour+1)))
}

export function clockTime(hour) {
  return String(hour).padStart(2,'0') + ':00'
}

export function intervalAvailable(data,day,room,start,end) {
  if (!bookingDay(day) || !start || !end || start < clockTime(data.open) || end > clockTime(data.close)
      || start >= end || day + 'T' + start <= data.now.slice(0,16)) return false
  return !data.schedule.slots.some(slot => slot.day === day && (slot.room === room || slot.bookingId)
    && (!slot.status || ['PENDING','APPROVED'].includes(slot.status))
    && start < (slot.end || clockTime(slot.hour+1)).slice(0,5) && (slot.start || clockTime(slot.hour)).slice(0,5) < end)
}

export function upcomingBookings({ now, schedule }) {
  return schedule.slots.filter(slot => slot.bookingId
    && (!slot.status || ['PENDING', 'APPROVED'].includes(slot.status))
    && slot.day + 'T' + (slot.start || clockTime(slot.hour)).slice(0, 5) > now.slice(0, 16))
}

function searchKey(text) {
  return text.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase().trim()
}

export function matchesRoom(room, query) {
  const key = searchKey(query)
  if (/^[a-f]$/.test(key)) return room.name.startsWith(key.toUpperCase()) && /^.[0-9]/.test(room.name)
    || (key === 'c' && /^Info[12]$/.test(room.name))
  return searchKey(room.name + ' ' + room.location).includes(key)
}

export function matchingRooms(data, day, { capacity, equipment, hour }) {
  return data.schedule.rooms
    .filter((room) => room.capacity >= capacity && (!equipment || room.equipment === equipment))
    .map((room) => ({
      room,
      hours: available(data, day, room.id).filter((h) => !hour || h === Number(hour)),
    }))
    .filter(({ hours }) => hours.length > 0)
}

export function weekStart(now, offset) {
  const monday = new Date(now.slice(0, 10) + 'T12:00:00Z')
  monday.setUTCDate(monday.getUTCDate() + offset * 7 - ((monday.getUTCDay() + 6) % 7))
  return monday.toISOString().slice(0, 10)
}

export function groupSessions(rows, day, query) {
  const groups = new Map()
  const term = normalize(query.trim())
  for (const row of rows) {
    if (day && row.jour !== day) continue
    const description = [row.intitule, row.salle, row.prof, row.type_seance].join(' ')
    if (!normalize(description).includes(term)) continue
    if (!groups.has(row.id)) groups.set(row.id, [])
    groups.get(row.id).push(row)
  }
  return [...groups.values()]
}
