import assert from 'node:assert/strict'

const origin = process.env.TEST_URL || 'http://127.0.0.1:8080'
export const headers = { 'X-SmartCampus': '1' }
export const request = (path, options) => fetch(origin + path, options)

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
