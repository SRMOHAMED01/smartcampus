import React, { useState } from 'react'
import { CalendarDays, Clock3, MapPin, Search } from 'lucide-react'
import Feedback from '../shared/Feedback'
import { useResource } from '../shared/useResource'
import { dateLabel, normalize } from '../shared/format'
import Exports from './Exports'
import './exams.css'

const types = { PARTIEL: 'Partiel', CONTROLE: 'Contrôle', EXAMEN_FINAL: 'Examen final' }
const typeName = exam => types[exam.type] || exam.type?.replaceAll('_', ' ') || 'Examen'
const period = exam => exam.debut.slice(0, 5) + ' – ' + exam.fin.slice(0, 5)
const begins = exam => exam.date + 'T' + exam.debut.slice(0, 5)

export default function Exams({ now }) {
  const resource = useResource('/api/v1/dashboard')
  const [query, search] = useState('')
  const [scope, setScope] = useState('all')
  if (!resource.data) return <Feedback {...resource} />

  const exams = resource.data.exams || []
  const term = normalize(query.trim())
  const upcoming = []
  const past = []
  for (const exam of exams) {
    const fields = [exam.intitule, exam.code, exam.salle, exam.groupe, exam.filiere, typeName(exam)]
    if (!normalize(fields.join(' ')).includes(term)) continue
    const ended = exam.date + 'T' + exam.fin.slice(0, 5) <= now.slice(0, 16)
    if (ended) past.push(exam)
    else upcoming.push(exam)
  }
  upcoming.sort((a,b) => begins(a).localeCompare(begins(b)))
  past.sort((a,b) => begins(b).localeCompare(begins(a)))
  const groups = [
    ['next', 'Calendrier des épreuves', upcoming],
    ['past', 'Examens passés', past],
  ].filter(([key]) => scope === 'all' || scope === key)
  const rows = groups.flatMap(([, , list]) => list)
  return <section className="exam-plan">
    <div className="exam-tools">
      <label><Search /><input type="search" placeholder="Matière, code, salle ou groupe"
        aria-label="Rechercher un examen" value={query} onChange={e => search(e.target.value)} /></label>
      <select aria-label="Période" value={scope} onChange={e => setScope(e.target.value)}>
        <option value="all">Toutes les dates</option>
        <option value="next">En cours et à venir</option>
        <option value="past">Examens passés</option>
      </select>
      <Exports title="Examens" headers={['Matière','Code','Type','Date','Horaires','Salle','Filière','Groupe']}
        rows={rows.map(e => [e.intitule,e.code,typeName(e),e.date,period(e),e.salle,e.filiere,e.groupe])} />
    </div>
    {scope !== 'past' && !upcoming.length && !term && <p className="exam-info" role="status">
      <CalendarDays /> Aucune épreuve à venir pour le moment.
    </p>}
    {!rows.length && (term || scope === 'past') && <div className="exam-info">
      Aucun résultat pour ces filtres.
      <button className="text-link" onClick={() => { setScope('all'); search('') }}>Tout afficher</button>
    </div>}
    {groups.map(([key, label, list]) => list.length > 0 && <section className="exam-block" key={key}>
      <h2>{label} <span>{list.length}</span></h2>
      <div className="exam-list">{list.map((exam, i) => (
        <article className="exam-item" key={exam.id} data-next={key === 'next' && i === 0}>
          <time dateTime={exam.date}><b>{exam.date.slice(-2)}</b>{dateLabel(exam.date, { month: 'short' })}</time>
          <div className="exam-course">
            <div><span>{typeName(exam)}</span> {exam.code}</div>
            <h3>{exam.intitule}</h3>
            <small>{[exam.filiere, exam.groupe].filter(Boolean).join(' · ')}</small>
          </div>
          <div className="exam-time">
            <strong><Clock3 /> {period(exam)}</strong>
            {dateLabel(exam.date, { dateStyle: 'full' })}
          </div>
          <div className="exam-room"><MapPin />{exam.salle || 'Salle à préciser'}</div>
        </article>
      ))}</div>
    </section>)}
  </section>
}
