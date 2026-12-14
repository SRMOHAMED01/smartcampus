import React, { useState } from 'react'
import { request } from '../shared/api'
import { useResource } from '../shared/useResource'
import Feedback from '../shared/Feedback'

const fields = { cc: 'CC', tp: 'TP', exam: 'Examen', result: 'Finale' }

function GradeRow({ entry, teacher }) {
  const { grades, name, groupe, absent, justified } = entry
  const [message, setMessage] = useState('')
  const [saving, setSaving] = useState(false)
  const [failed, setFailed] = useState(false)
  async function save(event) {
    event.preventDefault()
    const values = new FormData(event.currentTarget)
    const body = { ...grades }
    for (const key of Object.keys(fields)) body[key] = Number(values.get(key))
    setSaving(true)
    setFailed(false)
    setMessage('Enregistrement…')
    try {
      const message = await request('/api/v1/grades', { method: 'POST', body })
      setMessage(message)
    } catch (error) {
      setFailed(true)
      setMessage(error.message)
    } finally {
      setSaving(false)
    }
  }
  return (
    <form
      className="gradeRow"
      onSubmit={save}
      onChange={() => {
        setFailed(false)
        setMessage('Modifications non enregistrées')
      }}
    >
      <div>
        <strong>{teacher ? name + ' · n° ' + grades.student : entry.title}</strong>
        <div>
          {groupe && groupe + ' · '}Absences non justifiées · {absent} · Justifiées · {justified}
        </div>
      </div>
      <fieldset disabled={saving}>
        {Object.entries(fields).map(([key, label]) => (
          <label key={key}>
            {label}
            {teacher ? (
              <input
                type="number"
                min="0"
                max="20"
                step="0.01"
                required
                name={key}
                aria-label={label + ' · ' + name}
                defaultValue={grades[key] ?? ''}
              />
            ) : (
              <strong>{grades[key] ?? '—'}</strong>
            )}
          </label>
        ))}
        {teacher && <button className="primary">Enregistrer</button>}
      </fieldset>
      {message && <small role={failed ? 'alert' : 'status'}>{message}</small>}
    </form>
  )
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
              <GradeRow key={row.grades.student} entry={row} teacher={teacher} />
            ))}
        </div>
      ))}
    </section>
  )
}
