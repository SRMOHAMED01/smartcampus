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
