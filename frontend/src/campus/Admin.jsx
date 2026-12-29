import React, { useEffect, useState } from 'react'
import Feedback from '../shared/Feedback'
import { MutationForm } from '../shared/Dialogs'
import { useResource } from '../shared/useResource'
import './admin.css'
import { Inventory } from './Management'
import { DoorOpen, Users, Boxes, CalendarDays, Clock3, Check, X } from 'lucide-react'
import { dateLabel, normalize } from '../shared/format'
import { request } from '../shared/api'

const path = '/api/v1/admin/room-bookings'
const statuses = {
  PENDING: 'En attente', APPROVED: 'Approuvée', REJECTED: 'Refusée',
  CANCELLED: 'Annulée', EXPIRED: 'Expirée',
}

export default function Admin() {
  const [query, search] = useState('')
  const [type, selectType] = useState('')
  const [inventory, inspect] = useState(null)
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

  const visible = (bookings.data || []).filter(row =>
    (!type || row.equipment[type] > 0) &&
    normalize([row.room, row.requester, row.purpose, row.day, row.id].join(' ')).includes(normalize(query.trim())))
    .sort((a,b) => Number(b.status === 'PENDING') - Number(a.status === 'PENDING') ||
      (a.status === 'PENDING' ? 1 : -1) * (a.day + a.startTime).localeCompare(b.day + b.startTime))

  return <section className="admin-list">
    <div className="admin-heading">
      <h2>Demandes <small>{bookings.data ? visible.length : '…'}</small></h2>
      <a href="/etudiants#equipment"><Boxes /> Gérer les équipements</a>
    </div>
    <div className="admin-tools">
      <input type="search" aria-label="Rechercher une réservation" placeholder="Salle, demandeur ou motif"
        value={query} onChange={e => search(e.target.value)} />
      <select aria-label="Équipement demandé" value={type} onChange={e => selectType(e.target.value)}>
        <option value="">Tous les équipements</option>
        {equipment.data?.map(t => <option key={t.id} value={t.id}>{t.name}</option>)}
      </select>
      <select aria-label="Statut" value={status} onChange={event => filter(event.target.value)}>
        <option value="">Tous les statuts</option>
        {Object.entries(statuses).map(([key, label]) => <option key={key} value={key}>{label}</option>)}
      </select>
    </div>
    {message && <p role="status">{message}</p>}
    {!equipment.data && <Feedback {...equipment} />}
    {!bookings.data && <Feedback {...bookings} />}
    {bookings.data && !visible.length && <p>Aucune demande pour ces critères.</p>}
    {visible.map(row => <article className="admin-request" id={'demande-' + row.id} key={row.id}>
      <div className="request-top">
        <h3><DoorOpen /> {row.room} <small>#{row.id}</small></h3>
        <span className="booking-state" data-state={row.status}>{statuses[row.status]}</span>
      </div>
      <div className="request-info">
        <span><CalendarDays />{dateLabel(row.day)}</span>
        <span><Clock3 />{row.startTime.slice(0,5)} – {row.endTime.slice(0,5)}</span>
        <span><Users />{row.requester} · {row.groupSize} pers.</span>
      </div>
      <div className="request-body">
        <div><strong>But de la réservation</strong><p>{row.purpose || 'Non renseigné'}</p></div>
        <div><strong>Équipements demandés</strong>
          <p>{!Object.keys(row.equipment).length && 'Aucun équipement demandé'}
            {Object.entries(row.equipment).map(([id, count]) =>
              <span className="gear-tag" key={id}>{names.get(id) || 'Équipement ' + id} × {count}</span>)}</p>
        </div>
      </div>
      {row.rejectionReason && <p>Motif du refus · {row.rejectionReason}</p>}
      <div className="request-actions">
        <button className="text-link" onClick={() => inspect(row)}><Boxes /> Inventaire · {row.room}</button>
        {row.status === 'PENDING' && <>
          <button className="secondary" onClick={() => choose({row, approve: false})}><X /> Refuser</button>
          <button className="primary" onClick={() => choose({row, approve: true})}><Check /> Approuver</button>
        </>}
      </div>
    </article>)}
    {inventory && <Inventory id={inventory.roomId} name={inventory.room} close={() => inspect(null)} success={notify} />}
    {decision && <MutationForm title={(decision.approve ? 'Approuver' : 'Refuser') + ' · ' + decision.row.room}
      close={() => choose(null)} onSuccess={value => { notify(value); bookings.reload() }}
      save={values => request(path + '/' + decision.row.id + (decision.approve ? '/approve' : '/reject'), {
        method: 'POST', body: decision.approve ? undefined : Object.fromEntries(values),
      })}>
      <p>{decision.row.requester} · {dateLabel(decision.row.day)} · {decision.row.startTime.slice(0,5)} – {decision.row.endTime.slice(0,5)}</p>
      {decision.row.purpose && <p>{decision.row.purpose}</p>}
      {!decision.approve && <label>Motif du refus<input name="reason" required /></label>}
    </MutationForm>}
  </section>
}
