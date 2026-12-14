import assert from 'node:assert/strict'

const origin = process.env.TEST_URL || 'http://127.0.0.1:8080'
export const headers = { 'X-SmartCampus': '1' }
export async function request(path, options = {}) {
  if (!options.method || options.method === 'GET') return fetch(origin + path, options)
  const headers = { ...options.headers }
  const token = await fetch(origin + '/api/v1/csrf', { headers })
  assert.equal(token.status, 200)
  headers.cookie = token.headers.get('set-cookie')?.split(';')[0] || headers.cookie
  headers['X-CSRF-TOKEN'] = (await token.json()).token
  if (typeof options.body === 'string') headers['Content-Type'] = 'application/json'
  return fetch(origin + path, { ...options, headers })
}

export async function login(email, previousSession) {
  const response = await request('/login', {
    method: 'POST',
    headers: previousSession ? { ...headers, cookie: previousSession } : headers,
    body: new URLSearchParams({ email, password: 'Passw0rd!2026' }),
    redirect: 'manual',
  })
  assert.equal(response.status, 204)
  const cookie = response.headers.get('set-cookie')
  assert.match(cookie, /^SESSIONID=[^;]+;/)
  assert.match(cookie, /; HttpOnly/i)
  assert.match(cookie, /; SameSite=Lax/i)
  return cookie.split(';')[0]
}
