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

const teacher = await login('prof.ahmed@usms.ac.ma')
const other = await login('prof.sara@usms.ac.ma')
const student = await login('etudiant@usms.ac.ma')
const peer = await login('fatima@usms.ac.ma')
async function week(cookie, offset = -1) {
  const res = await request('/api/v1/week/' + offset, { headers: { cookie } })
  assert.equal(res.status, 200)
  return res.json()
}
const roster = await week(teacher)
const mine = await week(student)
const session = mine.find(x => roster.some(y => y.id === x.id && y.student === x.student))
assert.ok(session)
assert.ok(mine.every(x => x.student === session.student))
assert.ok((await week(peer)).every(x => x.student !== session.student))
async function mark(cookie, status, date = session.date) {
  const res = await request('/api/v1/attendance', {
    method: 'POST', headers: { ...headers, cookie },
    body: JSON.stringify({ session: session.id, student: session.student, date, status }),
  })
  return res.status
}
assert.equal(await mark(student, 'Absent'), 403)
assert.equal(await mark(other, 'Absent'), 400)
assert.equal(await mark(teacher, 'Absent', (await week(student, 1))[0].date), 400)
for (const status of ['Absent', 'Justifié', 'Présent']) {
  assert.equal(await mark(teacher, status), 200)
  assert.equal((await week(student)).find(x => x.id === session.id).status, status)
}
async function grades(cookie) {
  const response = await request('/api/v1/grades', { headers: { cookie } })
  assert.equal(response.status, 200)
  return response.json()
}
async function update(cookie, grades) {
  return (await request('/api/v1/grades', {
    method: 'POST', headers: { ...headers, cookie }, body: JSON.stringify(grades),
  })).status
}
const rows = await grades(teacher)
const original = rows.find(row => row.grades.student === session.student && row.title === session.intitule).grades
const next = { ...original, cc: 0, tp: 20, exam: 12.75, result: 13 }
assert.equal(await update(student, next), 403)
assert.equal(await update(other, next), 400)
assert.equal(await update(teacher, { ...next, exam: 21 }), 400)
assert.equal(await update(teacher, { ...next, student: 999999 }), 400)
assert.equal(await update(teacher, next), 200)
const results = await grades(student)
assert.ok(results.every(row => row.grades.student === session.student))
assert.deepEqual(results.find(row => row.grades.course === next.course).grades, next)
assert.ok((await grades(peer)).every(row => row.grades.student !== session.student))
assert.equal(await update(teacher, original), 200)
console.log('Attendance and grade checks passed')
