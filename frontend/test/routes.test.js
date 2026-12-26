import test from 'node:test'
import assert from 'node:assert/strict'
import { routes, resolvePage, isPublicPage } from '../src/routes.js'

test('campus paths, legacy links and role-specific views', () => {
  assert.equal(resolvePage({ pathname: '/campus' }, 'ETUDIANT'), 'dashboard')
  assert.equal(resolvePage({ pathname: '/emploi-du-temps' }, 'ETUDIANT'), 'week')
  assert.equal(resolvePage({ pathname: '/examens' }, 'ETUDIANT'), 'exams')
  assert.equal(resolvePage({ pathname: '/salles' }, 'ETUDIANT'), 'rooms')
  assert.equal(resolvePage({ pathname: '/absences' }, 'PROFESSEUR'), 'attendance')
  assert.equal(resolvePage({ pathname: '/notes' }, 'PROFESSEUR'), 'grades')
  assert.equal(resolvePage({ pathname: '/notes' }, 'ADMINISTRATEUR'), 'dashboard')
  assert.equal(resolvePage({ pathname: '/etudiants' }, 'ADMINISTRATEUR'), 'students')
})

test('only the university landing page is public', () => {
  assert.equal(isPublicPage({ pathname: '/', hash: '' }), true)
  assert.equal(isPublicPage({ pathname: '/index.html', hash: '' }), true)
  assert.equal(resolvePage({ pathname: '/login' }, 'ETUDIANT'), 'dashboard')
})
