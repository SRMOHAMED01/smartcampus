import { normalize } from './shared/format.js'

export function calendar(now, days) {
  const date = new Date(now.slice(0, 10) + 'T12:00:00Z')
  return Array.from({ length: days }, () => {
    const day = date.toISOString().slice(0, 10)
    date.setUTCDate(date.getUTCDate() + 1)
    return day
  })
}

export function future(now, day, hour) {
  return day > now.slice(0, 10) || (day === now.slice(0, 10) && hour > Number(now.slice(11, 13)))
}

export function available(data, day, room) {
  return Array.from({ length: data.close - data.open }, (_, i) => data.open + i).filter(
    (hour) =>
      future(data.now, day, hour) &&
      !data.schedule.slots.some(
        (slot) => slot.day === day && slot.hour === hour && (slot.room === room || slot.bookingId),
      ),
  )
}

export function upcomingBookings({ now, schedule }) {
  return schedule.slots.filter((slot) => slot.bookingId && future(now, slot.day, slot.hour))
}

export function matchingRooms(data, day, { capacity, equipment, hour }) {
  return data.schedule.rooms
    .filter((room) => room.capacity >= capacity && (!equipment || room.equipment === equipment))
    .map((room) => ({
      room,
      hours: available(data, day, room.id).filter((h) => !hour || h === Number(hour)),
    }))
    .filter(({ hours }) => !hour || hours.length)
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
