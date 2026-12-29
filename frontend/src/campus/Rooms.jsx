import React, { useEffect, useRef, useState } from 'react'
import {
  Check,
  CalendarCheck,
  ChevronLeft,
  ChevronRight,
  Sunrise, Sun, ArrowUpRight, Clock3, CircleCheck, CircleX, Hourglass, Ban, Plus,
  MapPin,
  Users,
  X,
} from 'lucide-react'
import { bookingDay, bookingWeek, matchesRoom, matchingRooms, intervalAvailable, clockTime } from '../planning'
import { useResource } from '../shared/useResource'
import './room-cards.css'
import './reservations.css'
import Feedback from '../shared/Feedback'
import { request } from '../shared/api'
import { dateLabel, time } from '../shared/format'

function Confirm({ selection, close, submit }) {
  const dialog = useRef(null)
  const [purpose, describe] = useState('')
  const [busy, setBusy] = useState(false)
  const { room, day, hour, bookingId } = selection
  useEffect(() => {
    dialog.current.showModal()
  }, [])
  return (
    <dialog
      ref={dialog}
      onCancel={(e) => (busy ? e.preventDefault() : close())}
      aria-labelledby="confirm"
    >
      <button className="exit icon-button" aria-label="Fermer" onClick={close} disabled={busy}>
        <X />
      </button>
      <span className="kicker">{bookingId ? 'Annulation' : 'Réservation'}</span>
      <h2 id="confirm">{bookingId ? 'Annuler cette réservation ?' : 'Confirmer la demande ?'}</h2><strong>{room.name}</strong>
      {room.location && <p>{room.location} · {room.capacity} places</p>}
      <p>
        {dateLabel(day, { dateStyle: 'full' })}
        <br />
        {selection.start || time(hour)} – {selection.end || time(hour + 1)}
      </p>
      {!bookingId && <div className="request-details">
        <p><Users /> {selection.groupSize} personne{selection.groupSize > 1 ? 's' : ''}</p>
        <strong>Équipements demandés</strong>
        <p>{selection.equipmentLabels.join(' · ') || 'Aucun équipement demandé'}</p>
        <label>But de la réservation
          <textarea required maxLength={300} rows={3} value={purpose}
            placeholder="Ex. Préparation de la soutenance du projet de génie logiciel"
            onChange={event => describe(event.target.value)} />
        </label>
        <small>{purpose.length}/300 · Visible par l’administration</small>
      </div>}
      <button
        className="primary"
        disabled={busy || (!bookingId && !purpose.trim())}
        onClick={() => {
          setBusy(true)
          submit({ ...selection, purpose: purpose.trim() })
        }}
      >
        {bookingId ? 'Confirmer l’annulation' : 'Envoyer la demande'}
        <Check />
      </button>
      <button disabled={busy} onClick={close}>Non</button>
    </dialog>
  )
}

const states = {
  PENDING: ['En attente', Hourglass],
  APPROVED: ['Approuvée', CircleCheck],
  REJECTED: ['Refusée', CircleX],
  CANCELLED: ['Annulée', Ban],
  EXPIRED: ['Expirée', Clock3],
}

function Reservations({ history, select, data, navigate }) {
  const [filter, setFilter] = useState('')
  if (!history.data) return <Feedback {...history} />
  const rooms = new Map(data.schedule.rooms.map(room => [room.id, room]))
  const upcoming = []
  const archived = []
  for (const slot of history.data) {
    const active = ['PENDING', 'APPROVED'].includes(slot.status)
    const future = slot.day + 'T' + slot.start.slice(0, 5) > data.now.slice(0, 16)
    if (active && future) upcoming.push(slot)
    else archived.push(slot)
  }
  upcoming.sort((a, b) => a.day.localeCompare(b.day) || a.start.localeCompare(b.start))
  const groups = [['À venir', upcoming], ['Historique', archived]]
    .map(([label, rows]) => [label, rows.filter(row => !filter || row.status === filter)])

  return <section className="my-bookings">
    <div className="booking-tools">
      <select aria-label="Filtrer par statut" value={filter} onChange={event => setFilter(event.target.value)}>
        <option value="">Tous les statuts ({history.data.length})</option>
        {Object.entries(states).map(([key, [label]]) =>
          <option key={key} value={key}>{label} ({history.data.filter(row => row.status === key).length})</option>)}
      </select>
      <button className="primary" onClick={() => navigate('rooms')}><Plus /> Réserver une salle</button>
    </div>
    {!history.data.length && <div className="booking-empty">
      <CalendarCheck /><h2>Aucune réservation</h2><p>Choisissez une salle et un créneau pour envoyer votre première demande.</p>
    </div>}
    {filter && groups.every(([, rows]) => !rows.length) && <div className="booking-empty">
      <p>Aucune réservation avec ce statut.</p>
      <button className="text-link" onClick={() => setFilter('')}>Afficher toutes les réservations</button>
    </div>}
    {groups.map(([label, rows], index) => rows.length > 0 && <section key={label} className="booking-group">
      <h2>{label} <span>{rows.length}</span></h2>
      <div className="booking-list">
        {rows.map(slot => {
          const [status, Icon] = states[slot.status] || [slot.status, Clock3]
          const room = rooms.get(slot.room)
          const start = slot.start.slice(0, 5)
          const end = slot.end.slice(0, 5)
          return <article key={slot.bookingId} className="booking-entry">
            <time dateTime={slot.day}>
              <span>{dateLabel(slot.day, { month: 'short' })}</span>
              <b>{slot.day.slice(-2)}</b>
            </time>
            <div className="booking-place">
              <h3>{slot.name} <small>#{slot.bookingId}</small></h3>
              {slot.purpose && <p className="booking-purpose">{slot.purpose}</p>}
              {room && room.location !== room.name && <span><MapPin />{room.location}</span>}
            </div>
            <div className="booking-when">
              <strong><Clock3 />{start} – {end}</strong>
              <span>{dateLabel(slot.day, { dateStyle: 'full' })}</span>
            </div>
            <span className="booking-state" data-state={slot.status}><Icon />{status}</span>
            {index === 0 && <button className="booking-cancel"
              aria-label={'Annuler la réservation ' + slot.bookingId + ' · ' + slot.name}
              onClick={() => select({ ...slot, start, end, room: room || { id: slot.room, name: slot.name } })}>
              Annuler
            </button>}
            {slot.reason && <p className="booking-reason">Motif du refus · {slot.reason}</p>}
          </article>
        })}
      </div>
    </section>)}
  </section>
}

function RoomCard({ room, hours, types, open, close, start, end, reserve }) {
  const equipment = types.filter(type => room.quantities?.[type.id])
  const periods = [[open, 13, 'Matin', Sunrise], [13, close, 'Après-midi', Sun]]
  const tone = room.name.startsWith('Amphi') ? 'hall' : room.name === 'Bibliothèque' ? 'library'
    : room.name.startsWith('Info') ? 'lab' : room.name[0]
  return (
    <article className="room-card" data-tone={tone}>
      <div className="room-sign">
        <div>
          <h3>{room.name}</h3>
          {room.location !== room.name && <span><MapPin />{room.location}</span>}
        </div>
        <svg className="room-sketch" aria-hidden="true" viewBox="0 0 120 88" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinejoin="round">
          <path d="M6 58 51 35l63 31-46 21Z" fill="currentColor" fillOpacity=".09" />
          <path d="M6 58V21L51 1l63 29v36M51 1v34M6 58l45-23 63 31" />
          <path d="M13 26 44 12v17L13 44Z" fill="currentColor" fillOpacity=".18" />
          {[0, 1, 2].map(i => <path key={i} d="M0 0l11 5v18L0 18Z" transform={'translate(' + (61+i*16) + ' ' + (13+i*7.5) + ')'} />)}
          {[0, 1, 2, 3].map(i => <g key={i} transform={'translate(' + (21+i%2*23+Math.floor(i/2)*23) + ' ' + (48-i%2*11+Math.floor(i/2)*12) + ')'}>
            <path d="M0 0l15-7 12 6-15 7Z" fill="white" />
            <path d="M0 0v8m12-2v8M27-1v8" />
          </g>)}
        </svg>
      </div>
      <div className="room-body">
        <div className="room-facts">
          <span><Users />{room.capacity} places</span>
          {equipment.map(t => <span key={t.id}>{t.name} × {room.quantities[t.id]}</span>)}
        </div>
        {start ? <button className="room-range" onClick={() => reserve(start)}>
          Réserver de {start} à {end} <ArrowUpRight />
        </button> : <>
          <div className="room-count">
            <strong>{hours.length} créneau{hours.length > 1 ? 'x' : ''} disponible{hours.length > 1 ? 's' : ''}</strong>
            <span>1 h par créneau</span>
          </div>
          {periods.map(([from, to, label, Icon]) => (
            <div className="room-period" key={label}>
              <span><Icon />{label}</span>
              <div className="room-slots">
                {Array.from({ length: to - from }, (_, i) => from + i).map(hour => {
                  const free = hours.includes(hour)
                  return <button key={hour} disabled={!free}
                    aria-label={room.name + ' à ' + time(hour) + (free ? '' : ', indisponible')}
                    title={free ? time(hour) + ' – ' + time(hour + 1) : 'Indisponible'}
                    onClick={() => reserve(hour)}>{time(hour)}</button>
                })}
              </div>
            </div>
          ))}
        </>}
      </div>
    </article>
  )
}

function RoomSearch({ data, select, active }) {
  const {
    now,
    schedule: { rooms },
  } = data
  const [chosen, choose] = useState(null)
  const [dateError, setDateError] = useState('')
  const week = bookingWeek(data, chosen)
  const [capacity, setCapacity] = useState(1)
  const [roomQuery, findRoom] = useState('')
  const [needs, setNeeds] = useState({})
  const types = useResource(active ? '/api/v1/equipment' : null)
  const [start, setStart] = useState('')
  const [end, setEnd] = useState('')
  // Preserve the selected day and filters when visiting Mes réservations.
  if (!active) return null
  if (!types.data) return <Feedback {...types} />
  if (!week) return <p>Aucune date disponible.</p>
  const { dates, day, first, last, previous, next } = week
  function pick(date) {
    if (!date || date < first || date > last || !bookingDay(date)) {
      setDateError('Choisissez un jour ouvré entre le ' + dateLabel(first) + ' et le ' + dateLabel(last) + '.')
      return
    }
    setDateError('')
    choose(date)
  }
  const schedule = { ...data, schedule: { rooms, slots: data.schedule.slots.filter(slot => slot.day === day) } }
  const candidates = start || end
    ? rooms.filter(room => room.capacity >= capacity && intervalAvailable(schedule,day,room.id,start,end)).map(room => ({ room,hours: [start] }))
    : matchingRooms(schedule, day, { capacity })
  const visible = candidates.filter(({ room }) =>
    matchesRoom(room, roomQuery) &&
    Object.entries(needs).every(([id,n]) => (room.quantities?.[id] || 0) >= n))

  return (
    <>
      <section className="room-planner" aria-label="Calendrier des salles">
        <div className="planner-title">
          <h2><CalendarCheck /> Choisir un jour</h2>
          <span><Clock3 /> Lun. – Ven. · {time(data.open)} – {time(data.close)}</span>
        </div>
        <div className="booking-calendar">
          <div className="booking-week">
            <button aria-label="Semaine précédente" disabled={!previous} onClick={() => pick(previous)}><ChevronLeft /></button>
            <strong aria-live="polite">{dateLabel(dates[0], { day: 'numeric', month: 'short' })} – {dateLabel(dates[4], { day: 'numeric', month: 'short', year: 'numeric' })}</strong>
            <button aria-label="Semaine suivante" disabled={!next} onClick={() => pick(next)}><ChevronRight /></button>
          </div>
          <button onClick={() => pick(first)}>{first === now.slice(0,10) ? 'Aujourd’hui' : 'Premier jour ouvré'}</button>
          <label className="planner-date"><CalendarCheck />{dateLabel(day)}
            <input aria-label="Choisir une date" type="date" onClick={e => e.currentTarget.showPicker?.()} min={first} max={last} value={day} onChange={e => pick(e.target.value)} />
          </label>
        </div>
        {dateError && <p role="alert">{dateError}</p>}
        <div className="dates booking-days">
          {dates.map(d => (
            <button key={d} aria-label={dateLabel(d)} disabled={d < first || d > last} aria-pressed={day === d} onClick={() => pick(d)}>
              {d === now.slice(0, 10) ? 'Auj.' : dateLabel(d, { weekday: 'short' })}
              <strong>{Number(d.slice(-2))}<span> {dateLabel(d, { month: 'short' })}</span></strong>
            </button>
          ))}
        </div>
        <p className="availability-note">Sélectionnez un créneau d’une heure ou précisez le début et la fin pour une autre durée.</p>
      </section>
      <div className="filters">
        <h2>
          {visible.length} salle{visible.length === 1 ? '' : 's'}
        </h2>
        <label className="room-search">Salle ou département<input type="search" placeholder="C, Info1, F12, Génie…"
          value={roomQuery} onChange={event => findRoom(event.target.value)} /></label>
        <label>Début<input type="time" min="08:00" max="18:00" value={start} onChange={e => setStart(e.target.value)} /></label>
        <label>Fin<input type="time" min="08:00" max="18:00" value={end} onChange={e => setEnd(e.target.value)} /></label>
        <label>Nombre de personnes<input type="number" min="1" value={capacity}
          onChange={event => setCapacity(Math.max(1, Number(event.target.value)))} /></label>
        {types.data.map(type => <label key={type.id}>{type.name}
          <input type="number" min="0" value={needs[type.id] || 0}
            onChange={event => setNeeds({ ...needs, [type.id]: Math.max(0, Number(event.target.value)) })} />
        </label>)}
      </div>
      {!visible.length && (
        <div className="feedback">
          Aucune salle pour ces critères.{' '}
          <button
            className="secondary"
            onClick={() => {
              setStart(''); setEnd('')
              findRoom('')
              setCapacity(1)
              setNeeds({})
            }}
          >
            Effacer les filtres
          </button>
        </div>
      )}
      <section className="room-catalog" aria-label="Salles disponibles">
        {visible.map(({ room, hours }) => (
          <RoomCard key={room.id} room={room} hours={hours} types={types.data}
            open={data.open} close={data.close} start={start} end={end}
            reserve={hour => select({
              room, day, hour, start: start || clockTime(hour), end: end || clockTime(hour + 1),
              groupSize: capacity,
              equipmentLabels: types.data.filter(t => needs[t.id] > 0).map(t => t.name + ' × ' + needs[t.id]),
              equipment: Object.fromEntries(Object.entries(needs).filter(([, n]) => n > 0)),
            })} />
        ))}
      </section>
    </>
  )
}

export default function Rooms({ data, refresh, page, mine, navigate }) {
  const [selection, select] = useState(null)
  const [notice, setNotice] = useState(null)

  useEffect(() => {
    select(null)
    setNotice(null)
  }, [page])

  const history = useResource(page === 'mine' ? '/api/v1/bookings/mine' : null, { interval: 60000 })

  async function submit({ room, day, start, end, groupSize, equipment, purpose, bookingId }) {
    try {
      const message = bookingId
        ? await request('/api/v1/bookings/' + bookingId, { method: 'DELETE' })
        : await request('/api/v1/bookings', { method: 'POST', body: { room: room.id, day, start, end, groupSize, equipment, purpose } })
      setNotice({ message, failed: false })
    } catch (error) {
      setNotice({ message: error.message, failed: true })
    } finally {
      select(null)
      history.reload()
      refresh()
    }
  }

  return (
    <>
      {notice && (
        <div className="notice" role={notice.failed ? 'alert' : 'status'}>
          {notice.message}
          {!notice.failed && page === 'rooms' && (
            <button className="text-link" onClick={() => navigate('mine')}>
              Voir mes réservations
            </button>
          )}
          <button aria-label="Fermer" onClick={() => setNotice(null)}>
            <X />
          </button>
        </div>
      )}
      <RoomSearch data={data} select={select} active={page === 'rooms'} />
      {page === 'mine' && (
        <Reservations history={history} select={select} data={data} navigate={navigate} />
      )}
      {selection && <Confirm selection={selection} close={() => select(null)} submit={submit} />}
    </>
  )
}
