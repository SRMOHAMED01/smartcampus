// Run only against an isolated demo database initialized from docker/*.sql.
import assert from 'node:assert/strict'
import { headers, login, request } from './http.mjs'

const list = async (cookie) => (await request('/api/v1/rooms', { headers: { cookie } })).json()
const reserve = (cookie, room, day, hour) =>
  request('/api/v1/bookings', {
    method: 'POST',
    headers: { ...headers, cookie, 'Content-Type': 'application/json' },
    body: JSON.stringify({ room, day, hour }),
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
  '/connexion',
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
assert.equal((await request('/api/v1/session', { headers: { cookie: previous } })).status, 401)
assert.equal((await list(student)).role, 'ETUDIANT')
const professor = await login('prof.ahmed@usms.ac.ma')
const { now, schedule } = await list(student)
assert.equal(schedule.rooms.length, 6)
const tomorrow = new Date(now.slice(0, 10) + 'T12:00:00Z')
tomorrow.setUTCDate(tomorrow.getUTCDate() + 1)
const day = tomorrow.toISOString().slice(0, 10)
const missing = await reserve(student, 999999, day, 10)
assert.equal(missing.status, 404)
assert.equal((await missing.json()).status, 404)
assert.equal((await reserve(student, 1, day, 18)).status, 400)
const attempts = await Promise.all(
  [student, professor].map((cookie) => reserve(cookie, 1, day, 10)),
)
assert.deepEqual(attempts.map((r) => r.status).sort(), [201, 409])
const [owner, other] = attempts[0].status === 201 ? [student, professor] : [professor, student]
const id = (await list(owner)).schedule.slots.find(
  (s) => s.room === 1 && s.day === day && s.hour === 10,
).bookingId
assert.ok(id)
assert.equal(
  (await list(other)).schedule.slots.some((s) => s.bookingId === id),
  false,
)
assert.equal((await reserve(owner, 2, day, 10)).status, 409)
assert.equal((await cancel(other, id)).status, 404)
assert.equal((await cancel(owner, id)).status, 200)
assert.equal(
  (await list(owner)).schedule.slots.some((s) => s.bookingId === id),
  false,
)
assert.equal((await request('/logout', { method: 'POST', headers: { cookie: owner } })).status, 204)
assert.equal((await request('/api/v1/rooms', { headers: { cookie: owner } })).status, 401)
console.log(
  'OK: bundled UI, readiness, login, validation, concurrent reservations, privacy, cancellation and logout',
)
