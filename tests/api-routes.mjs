// Run against an isolated demo database only. Marks demo notifications as read.
import assert from 'node:assert/strict'
import { login, request } from './http.mjs'

async function check(path, cookie, expected = 200, method = 'GET', body) {
  const response = await request('/api/v1/' + path, {
    headers: cookie ? { cookie } : {}, method, body, redirect: 'manual',
  })
  assert.equal(response.status, expected, method + ' ' + path + ' returned ' + response.status)
  if (expected === 200) return response.json()
}

await check('session/bootstrap', null, 204)
await check('session', null, 401)
await check('notifications/unread-count', null, 401)

const accounts = { ETUDIANT: 'etudiant', PROFESSEUR: 'prof.ahmed', ADMINISTRATEUR: 'admin' }
let marked = 0
for (const [role, account] of Object.entries(accounts)) {
  const cookie = await login(account + '@usms.ac.ma')
  const admin = role === 'ADMINISTRATEUR'
  const student = role === 'ETUDIANT'
  for (const path of ['session/bootstrap', 'session']) assert.equal((await check(path, cookie)).role, role)
  const rooms = await check('rooms', cookie)
  const names = rooms.schedule.rooms.map(room => room.name)
  for (let i = 1; i <= 12; i++) assert.ok(names.includes('F' + i))
  assert.ok(!names.some(name => name.startsWith('Bureau')))
  assert.ok(Array.isArray(await check('equipment', cookie)))
  for (const path of ['materials', 'bookings/mine']) await check(path, cookie, admin ? 403 : 200)
  await check('absences', cookie, student ? 200 : 403)
  await check('absences/justifications', cookie)
  const form = new FormData()
  form.append('session', '1')
  form.append('heldOn', '2026-01-01')
  form.append('file', new Blob(['invalid'], { type: 'application/pdf' }), 'invalid.pdf')
  await check('absences/justifications', cookie, student ? 400 : 403, 'POST', form)
  for (const path of ['room-bookings', 'room-bookings?status=PENDING', 'users',
    'catalog/announcements', 'catalog/meetings']) {
    await check('admin/' + path, cookie, admin ? 200 : 403)
  }
  const { content } = await check('notifications?size=10', cookie)
  assert.ok(Array.isArray(content) && content.length <= 10)
  if (content.length) {
    await check('notifications/' + content[0].id + '/read', cookie, 200, 'POST')
    marked++
  }
  await check('notifications/read-all', cookie, 200, 'POST')
  assert.equal((await check('notifications/unread-count', cookie)).count, 0)
  console.log(role, 'OK')
}
console.log('Individual notifications checked:', marked)
