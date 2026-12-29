import test from 'node:test'
import assert from 'node:assert/strict'
import { questions, matchQuestion } from '../src/shared/faq.js'
import { resolvePage } from '../src/routes.js'

test('Questions libres et choix spécifiques au profil', () => {
  const student = questions('ETUDIANT')
  assert.equal(matchQuestion(student, 'Comment RÉSERVER une salle ?').key, 'rooms')
  assert.equal(matchQuestion(student, 'Annuler ma réservation de salle').key, 'mine')
  assert.equal(matchQuestion(student, 'justificatif absence').key, 'absence')
  assert.equal(matchQuestion(student, 'supports de cours').key, 'materials')
  assert.equal(matchQuestion(questions('ADMINISTRATEUR'), 'inventaire salle').key, 'gear')
  assert.equal(matchQuestion(questions('PROFESSEUR'), 'faire l’appel').key, 'call')
  assert.equal(matchQuestion(questions(), 'connexion').key, 'login')
  assert.equal(matchQuestion(student, 'météo demain'), undefined)
})
test('Les liens de la FAQ respectent les pages de chaque rôle', () => {
  for (const role of ['ETUDIANT','PROFESSEUR','ADMINISTRATEUR']) {
    for (const {href} of questions(role)) {
      if (href.startsWith('/#')) continue
      assert.notEqual(resolvePage(new URL(href,'http://localhost'),role),'dashboard',href)
    }
  }
})
