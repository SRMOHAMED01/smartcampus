import React, { useEffect, useState } from 'react'

const fields = { cc: 'CC', tp: 'TP', exam: 'Examen', result: 'Finale' }

function GradeRow({ entry, teacher }) {
  const { grades, name, groupe, absent, justified } = entry
  const [state, setState] = useState('')
  async function save(event) {
    event.preventDefault()
    const values = new FormData(event.currentTarget)
    const body = { ...grades }
    for (const key of Object.keys(fields)) body[key] = Number(values.get(key))
    setState('Enregistrement…')
    try {
      const response = await fetch('/api/v1/grades', {
        method: 'POST',
        headers: { 'X-SmartCampus': '1', 'Content-Type': 'application/json' },
        body: JSON.stringify(body),
      })
      if (!response.ok) throw new Error()
      setState('Notes enregistrées')
    } catch {
      setState('Échec de l’enregistrement. Réessayez.')
    }
  }
  return (
    <form className="gradeRow" onSubmit={save} onChange={() => setState('Modifications non enregistrées')}>
      <div>
        <strong>{teacher ? name + ' · n° ' + grades.student : entry.title}</strong>
        <div>{groupe} · {absent} non justifiée(s) · {justified} justifiée(s)</div>
      </div>
      <fieldset disabled={state === 'Enregistrement…'}>
        {Object.entries(fields).map(([key, label]) => (
          <label key={key}>{label}
            {teacher ? (
              <input type="number" min="0" max="20" step="0.01" required name={key}
                aria-label={label + ' · ' + name} defaultValue={grades[key] ?? ''} />
            ) : <strong>{grades[key] ?? '—'}</strong>}
          </label>
        ))}
        {teacher && <button className="primary">Enregistrer</button>}
      </fieldset>
      {state && <small aria-live="polite">{state}</small>}
    </form>
  )
}

export default function Grades({ teacher }) {
  const [entries, setEntries] = useState(null)
  const [course, setCourse] = useState('')
  const [attempt, retry] = useState(0)
  useEffect(() => {
    let active = true
    fetch('/api/v1/grades')
      .then(res => {
        if (!res.ok) throw new Error()
        return res.json()
      })
      .then(rows => { if (active) setEntries(rows) })
      .catch(() => { if (active) setEntries(false) })
    return () => { active = false }
  }, [attempt])
  if (entries === null) return <p>Chargement…</p>
  if (!entries) return <button onClick={() => retry(attempt + 1)}>Notes indisponibles · Réessayer</button>
  if (!entries.length) return <p>Aucun cours associé à votre profil.</p>
  const courses = new Map(entries.map(row => [row.grades.course, row.title]))
  return (
    <section className="grades">
      <div className="weekbar">
        <h2>{teacher ? 'Carnet de notes' : 'Mes résultats'}</h2>
        <select aria-label="Cours" value={course} onChange={e => setCourse(e.target.value)}>
          <option value="">Tous les cours</option>
          {[...courses].map(([id, title]) => <option key={id} value={id}>{title}</option>)}
        </select>
      </div>
      <p>Absences cumulées par cours. {teacher ? 'Saisissez les quatre notes sur 20, y compris la finale.' : 'Un tiret indique une note non renseignée.'}</p>
      {[...courses].map(([id, title]) => (
        <div key={id} hidden={!!course && Number(course) !== id}>
          {teacher && <h3>{title}</h3>}
          {entries.filter(row => row.grades.course === id).map(row =>
            <GradeRow key={row.grades.student} entry={row} teacher={teacher} />
          )}
        </div>
      ))}
    </section>
  )
}
