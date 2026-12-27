import test from 'node:test'
import assert from 'node:assert/strict'
import { AxiosError } from 'axios'
import { client, request, sessionExpired, sessionPath } from '../src/shared/api.js'

test('login and JSON writes use Spring CSRF tokens, refreshing after login', async () => {
  const calls = []
  let tokens = 0
  client.defaults.adapter = async config => {
    if (config.url === '/api/v1/csrf') return { data: { token: 'test' + ++tokens } }
    calls.push(config)
    return config.url === '/login' ? { status: 204 } : { status: 201, data: { message: 'OK' } }
  }
  const body = new URLSearchParams({ email: 'test@usms.ac.ma', password: 'example' })
  assert.equal(await request('/login', { method: 'POST', body }), undefined)
  const booking = { room: 2, day: '2026-12-14', hour: 9 }
  assert.equal(await request('/api/v1/bookings', { method: 'POST', body: booking }), 'OK')
  await request('/api/v1/bookings/1', { method: 'DELETE' })
  assert.equal(calls[0].data, body.toString())
  assert.equal(calls[0].headers.get('X-CSRF-TOKEN'), 'test1')
  assert.equal(calls[1].headers.get('X-CSRF-TOKEN'), 'test2')
  assert.equal(calls[1].data, JSON.stringify(booking))
  assert.equal(calls[2].headers.get('X-CSRF-TOKEN'), 'test2')
  assert.equal(calls[2].data, undefined)
})

test('expired sessions clear private data and failed writes reject', async t => {
  globalThis.window = new EventTarget()
  t.after(() => { delete globalThis.window })
  const expire = t.mock.fn()
  window.addEventListener(sessionExpired, expire)
  client.defaults.adapter = async config => {
    if (config.url === '/api/v1/csrf') return { data: { token: 'test' } }
    throw new AxiosError('Unauthorized', 'ERR_BAD_REQUEST', config, null,
      { status: 401, data: { message: 'Connexion requise.' } })
  }
  await assert.rejects(request('/login', { method: 'POST' }), /Connexion requise/)
  assert.equal(expire.mock.callCount(), 0)
  await assert.rejects(request(sessionPath), /Connexion requise/)
  await assert.rejects(request('/api/v1/grades', { method: 'POST' }), /Connexion requise/)
  assert.equal(expire.mock.callCount(), 2)
  await assert.rejects(request('/api/v1/rooms', { signal: AbortSignal.abort() }), {name:'AbortError'})
  assert.equal(expire.mock.callCount(), 2)
})

test('timeouts and server errors produce safe messages', async () => {
  client.defaults.adapter = async () => { throw new AxiosError('internal details', 'ECONNABORTED') }
  await assert.rejects(request(sessionPath), /Délai dépassé/)
  client.defaults.adapter = async () => { throw new AxiosError('private') }
  await assert.rejects(request(sessionPath), /Service indisponible/)
})

test('optional bootstrap distinguishes anonymous visitors from a signed-in profile', async () => {
  assert.equal(sessionPath, '/api/v1/session')
  client.defaults.adapter = async () => ({ status: 200, data: { authenticated: false } })
  assert.equal(await request(sessionPath), null)
  const data = { authenticated: true, id: 7, role: 'ETUDIANT' }
  client.defaults.adapter = async () => ({ status: 200, data })
  assert.deepEqual(await request(sessionPath), data)
})
