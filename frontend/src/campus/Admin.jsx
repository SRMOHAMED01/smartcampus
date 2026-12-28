import React, { useEffect, useState } from 'react'
import Feedback from '../shared/Feedback'
import { MutationForm } from '../shared/Dialogs'
import { useResource } from '../shared/useResource'
import { dateLabel } from '../shared/format'
import { request } from '../shared/api'

const path = '/api/v1/admin/room-bookings'
const statuses = {
  PENDING: 'En attente', APPROVED: 'Approuvée', REJECTED: 'Refusée',
  CANCELLED: 'Annulée', EXPIRED: 'Expirée',
}

export default function Admin() {
  const [status, filter] = useState('')
  const [decision, choose] = useState(null)
  const [message, notify] = useState('')
  const bookings = useResource(path + (status ? '?status=' + status : ''))
  const equipment = useResource('/api/v1/equipment')
  const target = location.hash.slice(1)
  useEffect(() => {
    if (bookings.data && /^demande-\d+$/.test(target)) {
      document.getElementById(target)?.scrollIntoView({ block: 'center' })
    }
  }, [bookings.data, target])
  const names = new Map(equipment.data?.map(item => [String(item.id), item.name]))

  return <section>
    <div className="weekbar">
      <h2>Demandes de réservation</h2>
      <select aria-label="Statut" value={status} onChange={event => filter(event.target.value)}>
        <option value="">Tous les statuts</option>
        {Object.entries(statuses).map(([key, label]) => <option key={key} value={key}>{label}</option>)}
      </select>
    </div>
    {message && <p role="status">{message}</p>}
    {!bookings.data && <Feedback {...bookings} />}
    {bookings.data?.length === 0 && <p>Aucune demande.</p>}
    {bookings.data?.map(row => <article className="lesson record" id={'demande-' + row.id} key={row.id}>
      <div>
        <strong>{row.room} · {dateLabel(row.day)} · {row.startTime.slice(0,5)} – {row.endTime.slice(0,5)}</strong>
        <p>{row.requester} · Groupe de {row.groupSize}</p>
        {Object.entries(row.equipment).map(([id, count]) =>
          <p key={id}>{names.get(id) || 'Équipement ' + id} × {count}</p>)}
        <p>{statuses[row.status]} {row.rejectionReason}</p>
      </div>
      {row.status === 'PENDING' && <div>
        <button onClick={() => choose({row, approve: true})}>Approuver</button>
        <button onClick={() => choose({row, approve: false})}>Refuser</button>
      </div>}
    </article>)}
    {decision && <MutationForm title={(decision.approve ? 'Approuver' : 'Refuser') + ' · ' + decision.row.room}
      close={() => choose(null)} onSuccess={value => { notify(value); bookings.reload() }}
      save={values => request(path + '/' + decision.row.id + (decision.approve ? '/approve' : '/reject'), {
        method: 'POST', body: decision.approve ? undefined : Object.fromEntries(values),
      })}>
      {!decision.approve && <label>Motif du refus<input name="reason" required /></label>}
    </MutationForm>}
  </section>
}
