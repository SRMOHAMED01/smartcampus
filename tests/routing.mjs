import assert from 'node:assert/strict'
import { routes } from '../frontend/src/routes.js'

const origin = process.env.TEST_URL || 'http://127.0.0.1:8080'
const pages = ['/login', '/connexion', ...Object.values(routes)]
for (const path of pages) {
  for (const suffix of ['', '/?source=reload']) {
    const url = origin + path + suffix
    const response = await fetch(url, { redirect: 'manual' })
    assert.equal(response.status, 200, url)
    assert.match(response.headers.get('content-type'), /text\/html/, url)
    assert.match(await response.text(), /id="root"/, url)
  }
}
for (const path of ['/assets/missing.woff2', '/unknown-route', '/login-invalid']) {
  const response = await fetch(origin + path)
  assert.equal(response.status, 404, path)
  assert.doesNotMatch(await response.text(), /id="root"/, path)
}
assert.equal((await fetch(origin + '/ready')).status, 200)
const session = await fetch(origin + '/api/v1/session')
assert.deepEqual(await session.json(), { authenticated: false })
console.log(origin, pages.length, 'pages with and without trailing slash, 404s and proxy OK')
