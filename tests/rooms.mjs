// Run only against an isolated demo database initialized from docker/*.sql.
import assert from 'node:assert/strict'
import { headers, login, request } from './http.mjs'

const list = async (cookie) => (await request('/api/v1/rooms', { headers: { cookie } })).json()
const reserve = (cookie, room, day, hour, extra = {}) =>
  request('/api/v1/bookings', {
    method: 'POST',
    headers: { ...headers, cookie, 'Content-Type': 'application/json' },
    body: JSON.stringify({ room, day, hour, ...extra }),
  })
const cancel = (cookie, id) =>
  request('/api/v1/bookings/' + id, { method: 'DELETE', headers: { ...headers, cookie } })

assert.equal((await request('/ready')).status, 200)
const page = await (await request('/')).text()
const script = page.match(/src="(\/assets\/[^"]+\.js)"/)
assert.ok(script)
for (const path of [
  '/index.html',
  '/login',
  '/campus',
  '/connexion', '/supports', '/profil', '/reservations-salles', '/etudiants', '/annonces', '/reunions',
  '/emploi-du-temps',
  '/notes',
  '/absences',
  '/salles',
  '/reservations',
]) {
  assert.equal(await (await request(path)).text(), page, path)
}
assert.equal((await request('/favicon.svg')).status, 200)
assert.equal((await request('/unknown-route')).status, 404)
const bundle = await request(script[1])
assert.equal(bundle.status, 200)
assert.match(bundle.headers.get('content-type'), /javascript/)
assert.match(bundle.headers.get('cache-control'), /immutable/)
assert.equal((await request('/assets/missing.js')).status, 404)
assert.equal((await request('/api/v1/rooms')).status, 401)
const previous = await login('admin@usms.ac.ma')
const student = await login('etudiant@usms.ac.ma', previous)
assert.notEqual(student, previous)
assert.deepEqual(await (await request('/api/v1/session', { headers: { cookie: previous } })).json(), { authenticated: false })
assert.equal((await list(student)).role, 'ETUDIANT')
const professor = await login('prof.ahmed@usms.ac.ma')
const { now, schedule } = await list(student)
for (let i = 1; i <= 12; i++) assert.ok(schedule.rooms.some(room => room.name === 'F' + i))
assert.ok(schedule.rooms.every(room => room.location !== 'Administration'))
const tomorrow = new Date(now.slice(0, 10) + 'T12:00:00Z')
tomorrow.setUTCDate(tomorrow.getUTCDate() + 1)
while ([0, 6].includes(tomorrow.getUTCDay())) tomorrow.setUTCDate(tomorrow.getUTCDate() + 1)
const day = tomorrow.toISOString().slice(0, 10)
// A weekday ten weeks ahead must be visible, bookable and cancellable.
const future = new Date(tomorrow)
future.setUTCDate(future.getUTCDate() + 70)
const futureDay = future.toISOString().slice(0, 10)
const purpose = 'Révision du projet de génie logiciel'
const [item] = Object.keys(schedule.rooms.find(room => room.id === 1).quantities)
assert.ok(item)
const equipment = { [item]: 1 }
for (const invalid of ['   ', 'a'.repeat(301)]) {
  assert.equal((await reserve(student, 1, futureDay, 10, { purpose: invalid })).status, 400)
}
assert.equal((await reserve(student, 1, futureDay, 10, { purpose, equipment })).status, 201)
const advance = (await list(student)).schedule.slots.find(slot =>
  slot.room === 1 && slot.day === futureDay && slot.hour === 10 && slot.status === 'PENDING')
assert.ok(advance?.bookingId)
const myBookings = async cookie => (await request('/api/v1/bookings/mine', { headers: { cookie } })).json()
assert.equal((await myBookings(student)).find(row => row.bookingId === advance.bookingId).purpose, purpose)
assert.ok(!(await myBookings(professor)).some(row => row.bookingId === advance.bookingId))
const reviewer = await login('admin@usms.ac.ma')
const inbox = await (await request('/api/v1/admin/room-bookings?status=PENDING', { headers: { cookie: reviewer } })).json()
const received = inbox.find(row => row.id === advance.bookingId)
assert.equal(received.purpose, purpose)
assert.deepEqual(received.equipment, equipment)
assert.equal((await cancel(student, advance.bookingId)).status, 200)
const missing = await reserve(student, 999999, day, 10)
assert.equal(missing.status, 404)
assert.equal((await missing.json()).status, 404)
assert.equal((await reserve(student, 1, day, 18)).status, 400)
const crossRoomAttempts = await Promise.all([
  reserve(student, 1, day, 10),
  reserve(professor, 2, day, 10),
])
assert.deepEqual(crossRoomAttempts.map(r => r.status), [201, 201])
const crossRoomIds = await Promise.all([student, professor].map(async (cookie, index) =>
  (await list(cookie)).schedule.slots.find(s => s.room === index + 1 && s.day === day && s.hour === 10 && s.status === 'PENDING').bookingId))
assert.deepEqual(await Promise.all(crossRoomIds.map((id, index) =>
  cancel([student, professor][index], id).then(r => r.status))), [200, 200])
const attempts = await Promise.all(
  [student, professor].map((cookie) => reserve(cookie, 1, day, 10)),
)
assert.deepEqual(attempts.map(r => r.status), [201, 201])
const admin = await login('admin@usms.ac.ma')
const ids = await Promise.all([student, professor].map(async cookie =>
  (await list(cookie)).schedule.slots.find(s => s.day === day && s.hour === 10 && s.status === 'PENDING').bookingId))
// Initialize the session token before racing the approval writes.
assert.equal((await request('/api/v1/csrf', {headers: {cookie: admin}})).status, 200)
const decisions = await Promise.all(ids.map(id =>
  request('/api/v1/admin/room-bookings/' + id + '/approve', {method: 'POST', headers: {cookie: admin}})))
assert.deepEqual(decisions.map(r => r.status).sort(), [200, 409])
const losingIndex = decisions.findIndex(r => r.status === 409)
assert.equal((await cancel([student, professor][losingIndex], ids[losingIndex])).status, 200)
const [owner, other] = decisions[0].status === 200 ? [student, professor] : [professor, student]
const id = (await list(owner)).schedule.slots.find(
  (s) => s.room === 1 && s.day === day && s.hour === 10 && s.status === 'APPROVED',
).bookingId
assert.ok(id)
assert.equal(
  (await list(other)).schedule.slots.some((s) => s.bookingId === id),
  false,
)
assert.equal((await reserve(owner, 2, day, 10)).status, 201)
const otherRoomBooking = (await myBookings(owner)).find(row => row.room === 2 && row.day === day && row.start.slice(0, 5) === '10:00' && row.status === 'PENDING')
assert.ok(otherRoomBooking)
assert.equal((await cancel(owner, otherRoomBooking.bookingId)).status, 200)
assert.equal((await cancel(other, id)).status, 404)
assert.equal((await cancel(owner, id)).status, 200)
const history = await (await request('/api/v1/bookings/mine', {headers: {cookie: owner}})).json()
assert.equal(history.find(row => row.bookingId === id).status, 'CANCELLED')
const otherHistory = await (await request('/api/v1/bookings/mine', {headers: {cookie: other}})).json()
assert.ok(!otherHistory.some(row => row.bookingId === id))
const adminInbox = await (await request('/api/v1/notifications?size=10', {headers: {cookie: admin}})).json()
const notice = adminInbox.content.find(item => item.type === 'BOOKING_PENDING')
assert.ok(notice)
assert.equal((await request('/api/v1/notifications/' + notice.id + '/read', {
  method: 'POST', headers: { cookie: other },
})).status, 404)
assert.equal((await request('/logout', { method: 'POST', headers: { cookie: owner } })).status, 204)
assert.equal((await request('/api/v1/rooms', { headers: { cookie: owner } })).status, 401)
console.log(
  'OK: bundled UI, readiness, login, validation, concurrent reservations, privacy, cancellation and logout',
)
