// Run only against an isolated demo database initialized from docker/*.sql.
import assert from 'node:assert/strict'
const origin = process.env.TEST_URL || 'http://127.0.0.1:8080'
const headers = { 'X-SmartCampus': '1' }
const request = (path, options) => fetch(origin + path, options)

async function login(email) {
  const response = await request('/login', {
    method: 'POST',
    headers,
    body: new URLSearchParams({ email, password: 'Passw0rd!2026' }),
  })
  assert.equal(response.status, 204)
  return response.headers.get('set-cookie').split(';')[0]
}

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
for (const path of ['/campus', '/connexion', '/emploi-du-temps', '/notes', '/absences', '/salles', '/reservations']) {
  assert.equal(await (await request(path)).text(), page, path)
}
assert.equal((await request('/favicon.svg')).status, 200)
assert.equal((await request('/unknown-route')).status, 404)
assert.equal((await request(script[1])).status, 200)
assert.equal((await request('/api/v1/rooms')).status, 401)
const student = await login('etudiant@usms.ac.ma')
const professor = await login('prof.ahmed@usms.ac.ma')
const { now, schedule } = await list(student)
assert.equal(schedule.rooms.length, 6)
const tomorrow = new Date(now.slice(0, 10) + 'T12:00:00Z')
tomorrow.setUTCDate(tomorrow.getUTCDate() + 1)
const day = tomorrow.toISOString().slice(0, 10)
assert.equal((await reserve(student, 1, day, 18)).status, 400)
const attempts = await Promise.all([student, professor].map((cookie) => reserve(cookie, 1, day, 10)))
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
await request('/logout', { headers: { cookie: owner }, redirect: 'manual' })
assert.equal((await request('/api/v1/rooms', { headers: { cookie: owner } })).status, 401)
console.log(
  'OK: bundled UI, readiness, login, validation, concurrent reservations, privacy, cancellation and logout',
)
