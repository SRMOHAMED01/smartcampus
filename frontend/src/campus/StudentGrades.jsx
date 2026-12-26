import { GradeExports } from './Exports'
import React, { useMemo, useState } from 'react'
import Feedback from '../shared/Feedback'
import { useResource } from '../shared/useResource'

const PAGE_SIZE = 10

export default function StudentGrades() {
  const resource = useResource('/api/v1/grades')
  const [query, setQuery] = useState('')
  const [page, setPage] = useState(1)
  const entries = useMemo(() => resource.data || [], [resource.data])
  const filtered = entries.filter((entry) =>
    (entry.title || '').toLowerCase().includes(query.trim().toLowerCase()))
  const pages = Math.max(1, Math.ceil(filtered.length / PAGE_SIZE))
  const currentPage = Math.min(page, pages)
  const visible = filtered.slice((currentPage - 1) * PAGE_SIZE, currentPage * PAGE_SIZE)

  if (!resource.data) return <Feedback {...resource} />
  if (!entries.length) return <p>Aucune note publiée.</p>

  const semesterAverage = entries[0]?.semesterAverage
  return (
    <section className="grades">
      <GradeExports entries={filtered} />
      <div className="weekbar">
        <h2>Mes résultats publiés</h2>
        <input
          type="search"
          aria-label="Rechercher un module"
          placeholder="Rechercher un module"
          value={query}
          onChange={(event) => { setQuery(event.target.value); setPage(1) }}
        />
      </div>
      {semesterAverage != null && <p><strong>Moyenne générale :</strong> {semesterAverage}/20</p>}
      {!filtered.length && <p>Aucun module ne correspond à la recherche.</p>}
      {visible.map((entry) => (
        <article className="gradeRow" key={entry.grades.course}>
          <div>
            <strong>{entry.title}</strong>
            <div>CC : {entry.grades.cc ?? '—'} · TP : {entry.grades.tp ?? '—'} · Examen : {entry.grades.exam ?? '—'} · Finale : {entry.grades.result ?? '—'}</div>
          </div>
          <strong>Moyenne du module : {entry.courseAverage ?? '—'}</strong>
        </article>
      ))}
      {pages > 1 && (
        <div>
          <button disabled={currentPage === 1} onClick={() => setPage(currentPage - 1)}>Précédent</button>
          <span>Page {currentPage} / {pages}</span>
          <button disabled={currentPage === pages} onClick={() => setPage(currentPage + 1)}>Suivant</button>
        </div>
      )}
    </section>
  )
}
