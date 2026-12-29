// Only on an isolated demo instance. Imports one attendance record and sends a notification.
import assert from 'node:assert/strict'
import { login, request } from './http.mjs'

const student = await login('etudiant@usms.ac.ma')
const teacher = await login('prof.ahmed@usms.ac.ma')
const admin = await login('admin@usms.ac.ma')
const path = '/api/v1/imports/absences'
async function get(cookie, url) {
  const res = await request('/api/v1/' + url, { headers: { cookie } })
  assert.equal(res.status, 200)
  return res.json()
}
const key = 'attendance_same_day_only'
const initial = (await get(admin, 'admin/settings')).find(setting => setting.key === key).value
async function configure(value) {
  const res = await request('/api/v1/admin/settings', {
    method: 'PUT', headers: { cookie: admin }, body: JSON.stringify({ key, value }),
  })
  assert.equal(res.status, 200)
}
const { id } = await get(student, 'session')
const row = (await get(teacher, 'week/0')).find(r => r.student === id && r.started && !r.status)
  || (await get(teacher, 'week/-1')).find(r => r.student === id && !r.status)
assert.ok(row, 'An unmarked demo lesson is required')
const csv = '\uFEFF"session";"student";"date";"status"\r\n"' + [row.id, id, row.date, 'Absent'].join('";"') + '"'
async function upload(cookie, commit, status) {
  const body = new FormData()
  body.append('file', new Blob([csv], { type: 'text/csv' }), 'appel.csv')
  const res = await request(path + '?commit=' + commit, { method: 'POST', headers: { cookie }, body })
  assert.equal(res.status, status)
  return res.json()
}
const find = async () => (await get(student, 'absences')).find(r => r.session === row.id && r.date === row.date)
await upload(student, false, 403)
await upload(admin, false, 403)
try {
  await configure('false')
  const preview = await upload(teacher, false, 200)
  assert.deepEqual(preview.errors, [])
  assert.equal(await find(), undefined)
  assert.equal((await upload(teacher, true, 200)).imported, 1)
  assert.equal((await find()).status, 'Absent')
  console.log('CSV access, preview rollback, import and student attendance OK')
} finally {
  await configure(initial)
}
