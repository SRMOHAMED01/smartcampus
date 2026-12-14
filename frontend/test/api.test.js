import test from 'node:test'
import assert from 'node:assert/strict'
import { request, sessionExpired, sessionPath } from '../src/shared/api.js'

test('login uses form data and accepts the empty 204 response', async (t) => {
  const form = new URLSearchParams({ email: 'test@usms.ac.ma', password: 'example' })
  const fetch = t.mock.method(globalThis, 'fetch', async () => new Response(null, { status: 204 }))
  assert.equal(await request('/login', { method: 'POST', body: form }), undefined)
  const [path, options] = fetch.mock.calls[0].arguments
  assert.equal(path, '/login')
  assert.equal(options.body, form)
  assert.deepEqual(options.headers, { 'X-SmartCampus': '1' })
})

test('JSON writes and cancellations use the campus header', async (t) => {
  const fetch = t.mock.method(globalThis, 'fetch', async () => Response.json('Enregistré'))
  const body = { room: 1, day: '2026-12-14', hour: 9 }
  assert.equal(await request('/api/v1/bookings', { method: 'POST', body }), 'Enregistré')
  await request('/api/v1/bookings/1', { method: 'DELETE' })
  const post = fetch.mock.calls[0].arguments[1]
  const cancel = fetch.mock.calls[1].arguments[1]
  assert.equal(post.body, JSON.stringify(body))
  assert.deepEqual(post.headers, { 'X-SmartCampus': '1', 'Content-Type': 'application/json' })
  assert.equal(cancel.body, undefined)
  assert.deepEqual(cancel.headers, { 'X-SmartCampus': '1' })
})

test('an expired session cannot turn a failed save into a success', async (t) => {
  globalThis.window = new EventTarget()
  t.after(() => {
    delete globalThis.window
  })
  const expire = t.mock.fn()
  window.addEventListener(sessionExpired, expire)
  t.mock.method(globalThis, 'fetch', async () =>
    Response.json({ message: 'Connexion requise.' }, { status: 401 }),
  )
  await assert.rejects(request('/login', { method: 'POST' }), /Connexion requise/)
  assert.equal(expire.mock.callCount(), 0)
  assert.equal(await request(sessionPath), null)
  assert.equal(expire.mock.callCount(), 1)
  await assert.rejects(request('/api/v1/grades', { method: 'POST' }), /Connexion requise/)
  assert.equal(expire.mock.callCount(), 2)
  const signal = AbortSignal.abort()
  await assert.rejects(request('/api/v1/rooms', { signal }), { name: 'AbortError' })
  assert.equal(expire.mock.callCount(), 2)
})

test('errors display API messages and handle non-JSON or offline responses', async (t) => {
  const fetch = t.mock.method(globalThis, 'fetch', async () =>
    Response.json({ message: 'Conflit' }, { status: 409 }),
  )
  await assert.rejects(request('/api/v1/bookings'), /Conflit/)
  fetch.mock.mockImplementation(async () => new Response('internal details', { status: 503 }))
  await assert.rejects(request(sessionPath), /Service indisponible/)
  fetch.mock.mockImplementation(async () => {
    throw new TypeError('offline')
  })
  await assert.rejects(request(sessionPath), /Connexion au campus impossible/)
})
