import Exports from './Exports'
import React, { useMemo, useState } from 'react'
import Justifications from './Justifications'
import Feedback from '../shared/Feedback'
import { useResource } from '../shared/useResource'
import { request } from '../shared/api'

const PAGE_SIZE = 10

export default function StudentAbsences() {
  const resource = useResource('/api/v1/absences')
  const [query, setQuery] = useState('')
  const [status, setStatus] = useState('')
  const [page, setPage] = useState(1)
  const [notice, setNotice] = useState('')
  const entries = useMemo(() => resource.data || [], [resource.data])
  const filtered = entries.filter((entry) =>
    (entry.title || '').toLowerCase().includes(query.trim().toLowerCase()) &&
    (!status || entry.status === status))
  const pages = Math.max(1, Math.ceil(filtered.length / PAGE_SIZE))
  const currentPage = Math.min(page, pages)
  const visible = filtered.slice((currentPage - 1) * PAGE_SIZE, currentPage * PAGE_SIZE)
  const totals = entries.reduce((result, entry) => {
    result[entry.status] = (result[entry.status] || 0) + 1
    return result
  }, {})

  if (!resource.data) return <Feedback {...resource} />
  return (
    <section className="week">
      <Exports title="Absences" headers={['Module','Date','Statut']} rows={filtered.map(r => [r.title,r.date,r.status])} />
      <Justifications key={notice} />
      <div className="weekbar">
        <h2>Mes absences</h2>
        <input type="search" aria-label="Rechercher un module" placeholder="Module"
          value={query} onChange={(event) => { setQuery(event.target.value); setPage(1) }} />
        <select aria-label="Filtrer par statut" value={status}
          onChange={(event) => { setStatus(event.target.value); setPage(1) }}>
          <option value="">Tous les statuts</option>
          <option>Présent</option>
          <option>Absent</option>
          <option>Justifié</option>
        </select>
      </div>
      {notice && <p role="status">{notice}</p>}
      <p>Présences : {totals['Présent'] || 0} · Absences : {totals['Absent'] || 0} · Justifiées : {totals['Justifié'] || 0}</p>
      {!entries.length && <p>Aucun appel enregistré.</p>}
      {entries.length > 0 && !filtered.length && <p>Aucun résultat ne correspond aux filtres.</p>}
      {visible.map((entry) => (
        <div className="lesson" key={`${entry.session}-${entry.date}`}>
          <div><strong>{entry.title}</strong><br />{entry.date}</div>
          <strong className="location">{entry.status}</strong>
          {entry.status === 'Absent' && (
            <JustificationForm session={entry.session} heldOn={entry.date}
              onSubmitted={message => { setNotice(message); resource.reload() }} />
          )}
        </div>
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

function JustificationForm({ session, heldOn, onSubmitted }) {
  const [busy, setBusy] = useState(false)

  async function submit(event) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const body = new FormData()
    body.append('session', String(session))
    body.append('heldOn', heldOn)
    body.append('reason', form.get('reason') || '')
    body.append('file', form.get('file'))
    setBusy(true)
    try {
      onSubmitted(await request('/api/v1/absences/justifications', { method: 'POST', body }))
    } catch (error) {
      onSubmitted(error.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <form onSubmit={submit}>
      <label>Motif
        <input name="reason" />
      </label>
      <label>Justificatif PDF/JPG/PNG
        <input name="file" type="file"
          accept=".pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png" required />
      </label>
      <button className="secondary" disabled={busy}>{busy ? 'Envoi…' : 'Envoyer'}</button>
    </form>
  )
}
