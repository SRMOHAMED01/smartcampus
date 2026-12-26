// Run only against an isolated demo database initialized from docker/*.sql.
import assert from 'node:assert/strict'
import { headers, login, request } from './http.mjs'

const invalid = await request('/login', {
  method: 'POST',
  headers,
  body: new URLSearchParams({ email: 'etudiant@usms.ac.ma', password: 'invalid' }),
})
assert.equal(invalid.status, 401)
assert.equal((await invalid.json()).status, 401)
assert.equal(invalid.headers.has('set-cookie'), false)

const teacher = await login('prof.ahmed@usms.ac.ma')
const other = await login('prof.sara@usms.ac.ma')
const student = await login('etudiant@usms.ac.ma')
const peer = await login('fatima@usms.ac.ma')
const admin = await login('admin@usms.ac.ma')

async function dashboard(cookie, role) {
  const profile = await request('/api/v1/session', { headers: { cookie } })
  assert.equal(profile.status, 200)
  assert.equal((await profile.json()).role, role)
  const res = await request('/api/v1/dashboard', { headers: { cookie } })
  assert.equal(res.status, 200)
  const data = await res.json()
  if (role !== 'ADMINISTRATEUR') {
    assert.ok(!('users' in data))
    assert.ok(data.announcements.every((row) => ['TOUS', role].includes(row.cible)))
  }
  return data
}

const studentView = await dashboard(student, 'ETUDIANT')
const peerView = await dashboard(peer, 'ETUDIANT')
assert.ok(!('meetings' in studentView))
for (const section of ['courses', 'exams']) {
  assert.ok(studentView[section].some((row) => row.code === 'PW301'))
  assert.ok(!peerView[section].some((row) => row.code === 'PW301'))
}
const teacherView = await dashboard(teacher, 'PROFESSEUR')
assert.deepEqual(teacherView.courses.map((row) => row.code).sort(), ['BDA301', 'GL301'])
assert.ok(teacherView.meetings.length > 0)
const adminView = await dashboard(admin, 'ADMINISTRATEUR')
assert.ok(adminView.users.some((row) => row.role === 'ETUDIANT'))
assert.ok(adminView.users.every((row) => !('password' in row)))
assert.equal((await request('/api/v1/grades', { headers: { cookie: admin } })).status, 403)

async function week(cookie, offset = -1) {
  const res = await request('/api/v1/week/' + offset, { headers: { cookie } })
  assert.equal(res.status, 200)
  return res.json()
}
const roster = await week(teacher)
const mine = await week(student)
const session = mine.find((x) => roster.some((y) => y.id === x.id && y.student === x.student))
assert.ok(session)
assert.ok(mine.every((x) => x.student === session.student))
assert.ok((await week(peer)).every((x) => x.student !== session.student))
async function mark(cookie, status, date = session.date) {
  const res = await request('/api/v1/attendance', {
    method: 'POST',
    headers: { ...headers, cookie },
    body: JSON.stringify({ session: session.id, student: session.student, date, status }),
  })
  return res.status
}
async function sameDay(value) {
  const response = await request('/api/v1/admin/settings', {
    method: 'PUT', headers: {cookie: admin}, body: JSON.stringify({key: 'attendance_same_day_only', value}),
  })
  assert.equal(response.status, 200)
}
const settings = await (await request('/api/v1/admin/settings', {headers: {cookie: admin}})).json()
const initial = settings.find(setting => setting.key === 'attendance_same_day_only').value
await sameDay('false')
try {
  assert.equal(await mark(student, 'Absent'), 403)
  assert.equal(await mark(other, 'Absent'), 403)
  assert.equal(await mark(teacher, 'Absent', (await week(student, 1))[0].date), 400)
  for (const status of ['Absent', 'Justifié', 'Présent']) {
    assert.equal(await mark(teacher, status), 200)
    assert.equal((await week(student)).find((x) => x.id === session.id).status, status)
  }
  assert.ok(!(await week(student, 1)).find(row => row.id === session.id).status)
} finally {
  await sameDay(initial)
}
async function grades(cookie) {
  const response = await request('/api/v1/grades', { headers: { cookie } })
  assert.equal(response.status, 200)
  return response.json()
}
async function update(cookie, grades) {
  return (
    await request('/api/v1/grades', {
      method: 'POST',
      headers: { ...headers, cookie },
      body: JSON.stringify(grades),
    })
  ).status
}
// Fatima shares the programme and group but is not enrolled in Programmation Web.
const peerId = (await week(peer))[0].student
const web = (await week(other)).find((row) => row.intitule === 'Programmation Web')
assert.ok(web)
assert.ok(!(await week(peer)).some((row) => row.id === web.id))
assert.ok(!(await week(other)).some((row) => row.id === web.id && row.student === peerId))
const webGrade = (await grades(other)).find((row) => row.title === web.intitule).grades
assert.ok(!(await grades(peer)).some((row) => row.grades.course === webGrade.course))
assert.equal(await update(other, { ...webGrade, student: peerId }), 403)
const denied = await request('/api/v1/attendance', {
  method: 'POST',
  headers: { ...headers, cookie: other },
  body: JSON.stringify({ session: web.id, student: peerId, date: web.date, status: 'Absent' }),
})
assert.equal(denied.status, 403)

const rows = await grades(teacher)
const original = rows.find(
  (row) => row.grades.student === session.student && row.title === session.intitule,
).grades
const next = { ...original, cc: 0, tp: 20, exam: 12.75, result: 13 }
assert.equal(await update(student, next), 403)
assert.equal(await update(other, next), 403)
assert.equal(await update(teacher, { ...next, exam: 21 }), 400)
assert.equal(await update(teacher, { ...next, student: 999999 }), 403)
assert.equal(await update(teacher, next), 200)
async function publish() {
  const response = await request('/api/v1/grades/publish/' + next.course + '/' + next.student,
    {method: 'POST', headers: {cookie: teacher}})
  assert.equal(response.status, 200)
}
assert.ok(!(await grades(student)).some(row => row.grades.course === next.course))
await publish()
const results = await grades(student)
assert.ok(results.every((row) => row.grades.student === session.student))
assert.deepEqual(results.find((row) => row.grades.course === next.course).grades, next)
assert.ok((await grades(peer)).every((row) => row.grades.student !== session.student))
assert.equal(await update(teacher, original), 200)
await publish()
console.log('Session, dashboard, attendance and grade checks passed')
