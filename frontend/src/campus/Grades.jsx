import { GradeExports } from './Exports'
import CsvImport from './CsvImport'
import React, { useState } from 'react'
import { request } from '../shared/api'
import { useResource } from '../shared/useResource'
import Feedback from '../shared/Feedback'

import { MutationForm } from '../shared/Dialogs'

const fields = { cc: 'CC', tp: 'TP', exam: 'Examen', result: 'Finale' }

function GradeRow({ entry, refresh }) {
  const { grades, name } = entry
  const [action, choose] = useState('')
  const [message, notify] = useState('')
  async function save(values) {
    if (action === 'Publier') return request('/api/v1/grades/publish/' + grades.course + '/' + grades.student, { method: 'POST' })
    const body = { course: grades.course, student: grades.student }
    for (const key of Object.keys(fields)) body[key] = Number(values.get(key))
    if (action === 'Corriger') body.reason = values.get('reason')
    return request(action === 'Corriger' ? '/api/v1/grades/correct' : '/api/v1/grades', { method: 'POST', body })
  }
  return <article className="gradeRow">
    <div><strong>{name}</strong><p>{entry.groupe}</p></div>
    <div>{Object.entries(fields).map(([key, label]) => <p key={key}>{label} · {grades[key] ?? '—'}</p>)}</div>
    <div>{(grades.result == null ? ['Saisir'] : ['Corriger', 'Publier']).map(label =>
      <button key={label} onClick={() => choose(label)}>{label}</button>)}</div>
    {message && <p role="status">{message}</p>}
    {action && <MutationForm title={action + ' les notes de ' + name} close={() => choose('')}
      save={save} onSuccess={value => { notify(value); refresh() }}>
      {action !== 'Publier' && Object.entries(fields).map(([key, label]) =>
        <label key={key}>{label}<input required type="number" min="0" max="20" step=".01" name={key} defaultValue={grades[key] ?? ''} /></label>)}
      {action === 'Corriger' && <label>Motif<input required name="reason" /></label>}
    </MutationForm>}
  </article>
}

export default function Grades({ teacher }) {
  const resource = useResource('/api/v1/grades')
  const [course, setCourse] = useState('')
  const entries = resource.data
  if (!entries) return <Feedback {...resource} />
  if (!entries.length) return <p>Aucun cours associé à votre profil.</p>
  const courses = new Map(entries.map((row) => [row.grades.course, row.title]))
  return (
    <section className="grades">
      <div className="weekbar">
        <h2>{teacher ? 'Carnet de notes' : 'Mes résultats'}</h2>
        <select aria-label="Cours" value={course} onChange={(e) => setCourse(e.target.value)}>
          <option value="">Tous les cours</option>
          {[...courses].map(([id, title]) => (
            <option key={id} value={id}>
              {title}
            </option>
          ))}
        </select>
      </div>
      <GradeExports entries={entries.filter(row => !course || row.grades.course === Number(course))} />
      <CsvImport kind="grades" refresh={resource.reload} />
      <p>
        Absences cumulées par cours.{' '}
        {teacher
          ? 'Saisissez les quatre notes sur 20, y compris la finale.'
          : 'Un tiret indique une note non renseignée.'}
      </p>
      {[...courses].map(([id, title]) => (
        <div key={id} hidden={!!course && Number(course) !== id}>
          {teacher && <h3>{title}</h3>}
          {entries
            .filter((row) => row.grades.course === id)
            .map((row) => (
              <GradeRow key={row.grades.student} entry={row} refresh={resource.reload} />
            ))}
        </div>
      ))}
    </section>
  )
}
