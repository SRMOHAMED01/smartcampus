import { test } from 'node:test'
import assert from 'node:assert/strict'
import {
  available,
  bookingWeek,
  calendar,
  matchesRoom,
  matchingRooms,
  upcomingBookings,
  weekStart,
  groupSessions,
} from '../src/planning.js'

test('room search distinguishes blocks from department text and ignores accents', () => {
  const rooms = ['C01', 'C02', 'Info1', 'Info2', 'A1', 'Amphi 1', 'B3']
    .map(name => ({ name, location: name === 'B3' ? 'Cybersécurité' : '' }))
  const find = query => rooms.filter(room => matchesRoom(room, query)).map(room => room.name)
  assert.deepEqual(find(' c '), ['C01', 'C02', 'Info1', 'Info2'])
  assert.deepEqual(find('A'), ['A1'])
  assert.deepEqual(find('cybersecurite'), ['B3'])
  assert.deepEqual(find('info2'), ['Info2'])
})

test('room calendar moves across months and respects opening days and the last week', () => {
  const data = { now: '2026-12-29T18:00', days: 180, close: 18 }
  const first = bookingWeek(data)
  assert.equal(first.day, '2026-12-30')
  assert.equal(first.previous, undefined)
  const feb = bookingWeek(data, '2027-02-26')
  assert.equal(feb.next, '2027-03-05')
  assert.equal(bookingWeek(data, feb.next).previous, feb.day)
  assert.equal(bookingWeek(data, '2027-02-27').day, first.day)
  assert.equal(bookingWeek(data, first.last).next, undefined)
})

test('dates use campus time across year boundaries', () => {
  assert.deepEqual(calendar('2026-12-31T23:58', 2), ['2026-12-31', '2027-01-01'])
})

test('exclude past, started and occupied slots only for the selected room', () => {
  const day = '2026-12-10'
  const schedule = {
    slots: [
      { day, hour: 10, room: 1 },
      { day, hour: 11, room: 2, bookingId: 3 },
      { day, hour: 12, room: 2 },
    ],
  }
  assert.deepEqual(available({ now: day + 'T09:00', open: 8, close: 13, schedule }, day, 1), [11, 12])
})

test('room filters combine equipment, capacity and room-specific free start times', () => {
  const day = '2026-12-11'
  const rooms = [
    { id: 1, capacity: 4, equipment: 'Écran' },
    { id: 2, capacity: 8, equipment: 'Écran' },
    { id: 3, capacity: 10, equipment: 'Projecteur' },
  ]
  const slots = [
    { day, hour: 9, room: 1 },
    { day, hour: 10, room: 3, bookingId: 7 },
    { day, hour: 8, room: 2, bookingId: 6 },
  ]
  const data = { now: day + 'T08:20', open: 8, close: 12, schedule: { rooms, slots } }
  const filters = { capacity: 6, equipment: 'Écran', hour: '9' }
  assert.deepEqual(matchingRooms(data, day, filters), [{ room: rooms[1], hours: [9] }])
  assert.deepEqual(matchingRooms(data, day, { ...filters, hour: '10' }), [{ room: rooms[1], hours: [10] }])
  assert.deepEqual(matchingRooms(data, day, { ...filters, hour: '' }), [
    { room: rooms[1], hours: [9, 10, 11] },
  ])
  assert.deepEqual(upcomingBookings(data), [slots[1]])
})

test('week offsets use the Monday of the campus week', () => {
  assert.equal(weekStart('2027-01-03T23:59', 0), '2026-12-28')
  assert.equal(weekStart('2027-01-04T00:00', -1), '2026-12-28')
  assert.equal(weekStart('2027-01-04T00:00', 1), '2027-01-11')
})

test('the timetable keeps rosters together when filtering by day and text', () => {
  const lesson = { id: 1, jour: 'LUNDI', intitule: 'Réseaux', salle: 'Amphi A' }
  const rows = [
    { ...lesson, student: 10 },
    { ...lesson, student: 11 },
    { ...lesson, id: 2, jour: 'MARDI' },
  ]
  assert.deepEqual(groupSessions(rows, 'LUNDI', '  reseau '), [rows.slice(0, 2)])
  assert.equal(groupSessions(rows, '', 'amphi').length, 2)
  assert.deepEqual(groupSessions(rows, 'MARDI', 'physique'), [])
})
