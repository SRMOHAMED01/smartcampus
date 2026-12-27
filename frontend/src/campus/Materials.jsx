import React, { useState } from 'react'
import { Database, CodeXml, Workflow, BookOpen, Download, Upload, Search, FileText } from 'lucide-react'
import { useResource } from '../shared/useResource'
import Feedback from '../shared/Feedback'
import { MutationForm, FormModal } from '../shared/Dialogs'
import { request } from '../shared/api'
import { normalize } from '../shared/format'

const guides = {
  BDA301: {
    icon: Database, title: 'Index et plans d’exécution',
    concept: 'Un index B-tree range les clés dans un ordre qui facilite les recherches par égalité et par plage. Son entretien ajoute du travail à chaque insertion ou mise à jour.',
    exercise: 'Pour afficher les réservations d’une salle sur un mois, comparez les plans EXPLAIN avant et après la création d’un index sur (room_id, day). Que se passe-t-il si la requête ne filtre que la date ?',
    answer: 'L’égalité sur room_id permet de cibler une partie de l’index, puis de parcourir les dates dans cet intervalle. Sans la salle, les dates sont dispersées entre plusieurs groupes. Un parcours séquentiel peut alors coûter moins cher.',
  },
  GL301: {
    icon: Workflow, title: 'Du besoin au test d’acceptation',
    concept: 'Un scénario d’acceptation décrit un état initial, une action et un résultat observable. Chaque scénario doit pouvoir être reproduit avec des données précises.',
    exercise: 'Une salle est réservée de 10 h à 11 h. Écrivez deux scénarios pour une seconde demande, la première à 10 h 30 et la seconde à 11 h.',
    answer: 'Avec des intervalles ouverts à droite, la première demande chevauche la réservation et son approbation doit échouer. La seconde peut être approuvée si la salle est libre. Vérifiez aussi que le refus conserve la réservation initiale.',
  },
  PW301: {
    icon: CodeXml, title: 'HTTP et gestion des erreurs',
    concept: 'Une application web distingue une erreur de transport d’une réponse HTTP en échec. Avec fetch, une réponse 404 résout la promesse. Il faut consulter response.ok avant de traiter le contenu.',
    exercise: 'Une page de notes reçoit successivement les statuts 401, 403 et 200 avec une liste vide. Quelle interface afficher dans chaque cas ?',
    answer: 'Avec 401, effacer les données privées et proposer une reconnexion. Avec 403, expliquer que le compte ne dispose pas de cet accès. Avec 200 et une liste vide, indiquer qu’aucune note n’est publiée.',
  },
}

export default function Materials({ teacher }) {
  const files = useResource('/api/v1/materials')
  const dashboard = useResource('/api/v1/dashboard')
  const [course, select] = useState(null)
  const [guide, read] = useState(null)
  const [query, search] = useState('')
  const [filter, change] = useState(() => location.hash.slice(1))
  const [message, notify] = useState('')
  if (!files.data || !dashboard.data) return <Feedback {...(!files.data ? files : dashboard)} />
  const courses = dashboard.data.courses
  const active = courses.some(c => String(c.id) === filter) ? filter : ''
  const term = normalize(query.trim())
  const matches = courses.filter(c => !active || String(c.id) === active).map(c => {
    const sheet = guides[c.code]
    const match = normalize([c.intitule,c.prof,c.code].join(' ')).includes(term)
    const documents = files.data.filter(f => f.course === c.id && f.id && (match || normalize(f.filename).includes(term)))
    const revision = match || (sheet && normalize(sheet.title).includes(term)) ? sheet : null
    return { ...c, documents, revision, visible: match || documents.length || revision }
  }).filter(c => c.visible)

  return <section className="library">
    <div className="library-tools">
      <label className="search"><Search /><input type="search" aria-label="Rechercher un support"
        placeholder="Cours, enseignant ou fichier" value={query} onChange={event => search(event.target.value)} /></label>
      <select aria-label="Filtrer par cours" value={active} onChange={event => {
        change(event.target.value)
        history.replaceState(null, '', location.pathname + (event.target.value ? '#' + event.target.value : ''))
      }}>
        <option value="">Tous les cours ({courses.length})</option>
        {courses.map(c => <option key={c.id} value={c.id}>{c.intitule}</option>)}
      </select>
    </div>
    {message && <p role="status">{message}</p>}
    {!matches.length && <p className="feedback">{courses.length ? 'Aucun support trouvé.' : 'Aucun cours associé à votre profil.'}</p>}
    <div className="shelves">
      {matches.map(c => {
        const Icon = guides[c.code]?.icon || BookOpen
        return <article className="shelf" key={c.id} data-code={c.code}>
          <header><Icon /><span>{c.code} · {c.semestre}</span>
            <h2>{c.intitule}</h2><p>{teacher ? c.filiere : c.prof || c.filiere}</p>
          </header>
          {c.revision && <button className="resource-row" onClick={() => read(c.revision)}>
            <BookOpen /><span><small>Fiche SmartCampus</small>{c.revision.title}</span>
          </button>}
          {c.documents.map(file => <a className="resource-row" key={file.id} download href={'/api/v1/materials/' + file.id}>
            <FileText /><span><small>Document du cours</small>{file.filename}</span><Download />
          </a>)}
          {!c.documents.length && !term && <p>{teacher ? 'Vous pouvez déposer le premier support.' : 'Aucun fichier déposé par l’enseignant.'}</p>}
          {teacher && <button className="secondary" onClick={() => select(c)}><Upload /> Déposer un fichier</button>}
        </article>
      })}
    </div>
    {guide && <FormModal title={guide.title} close={() => read(null)}>
      <p>{guide.concept}</p><h3>Mise en pratique</h3><p>{guide.exercise}</p>
      <details><summary>Voir la correction</summary><p>{guide.answer}</p></details>
    </FormModal>}
    {course && <MutationForm title={'Déposer · ' + course.intitule} close={() => select(null)}
      save={body => request('/api/v1/materials/' + course.id,{ method: 'POST', body })}
      onSuccess={value => { notify(value); search(''); files.reload() }}>
      <label>Document · 5 Mio maximum<input type="file" required name="file" /></label>
    </MutationForm>}
  </section>
}
