import { test } from 'node:test'
import assert from 'node:assert/strict'
import { available, calendar } from '../src/planning.js'

test('dates use campus time across year boundaries', () => {
  assert.deepEqual(calendar('2026-12-31T23:58', 2), ['2026-12-31', '2027-01-01'])
})

test('exclude past, started, occupied and personally conflicting slots', () => {
  const day = '2026-12-12'
  const schedule = {
    slots: [
      { day, hour: 10, room: 1 },
      { day, hour: 11, room: 2, bookingId: 3 },
      { day, hour: 12, room: 2 },
    ],
  }
  assert.deepEqual(available({ now: day + 'T09:00', open: 8, close: 13, schedule }, day, 1), [12])
})
