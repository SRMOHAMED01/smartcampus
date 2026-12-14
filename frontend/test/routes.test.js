import test from 'node:test'
import assert from 'node:assert/strict'
import { routes, resolvePage, isPublicPage } from '../src/routes.js'

test('campus paths, legacy links and role-specific views', () => {
  for (const [page, pathname] of Object.entries(routes)) {
    assert.equal(resolvePage({ pathname }, 'PROFESSEUR'), page)
  }
  assert.equal(resolvePage({ pathname: '/notes/' }, 'ETUDIANT'), 'grades')
  assert.equal(resolvePage({ pathname: '/', hash: '#absences' }, 'PROFESSEUR'), 'attendance')
  assert.equal(resolvePage({ pathname: '/absences' }, 'ETUDIANT'), 'week')
  assert.equal(resolvePage({ pathname: '/notes' }, 'ADMINISTRATEUR'), 'week')
})

test('public anchors and old campus links resolve consistently', () => {
  for (const pathname of ['/', '/index.html']) {
    assert.equal(isPublicPage({ pathname, hash: '#professeurs' }), true)
    assert.equal(isPublicPage({ pathname, hash: '#notes' }), false)
    assert.equal(resolvePage({ pathname, hash: '#notes' }, 'ETUDIANT'), 'grades')
  }
  for (const pathname of ['/login', '/connexion/', '/dashboard/admin', ...Object.values(routes)]) {
    assert.equal(isPublicPage({ pathname }), false)
  }
})
