import React, { useEffect, useRef, useState } from 'react'
import {
  Check,
  CalendarCheck,
  ChevronLeft,
  ChevronRight,
  MapPin,
  Users,
  X,
} from 'lucide-react'
import { bookingDay, bookingWeek, matchesRoom, matchingRooms, intervalAvailable, clockTime } from '../planning'
import { useResource } from '../shared/useResource'
import Feedback from '../shared/Feedback'
import { request } from '../shared/api'
import { dateLabel, time } from '../shared/format'

function Confirm({ selection, close, submit }) {
  const dialog = useRef(null)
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
      <h2 id="confirm">Êtes-vous sûr ?</h2><strong>{room.name}</strong>
      <p>
        {room.location}{room.capacity ? " · " + room.capacity + " places" : ""}
      </p>
      <p>
        {dateLabel(day, { dateStyle: 'full' })}
        <br />
        {selection.start || time(hour)} – {selection.end || time(hour + 1)}
      </p>
      <button
        className="primary"
        disabled={busy}
        onClick={() => {
          setBusy(true)
          submit(selection)
        }}
      >
        Oui
        <Check />
      </button>
      <button disabled={busy} onClick={close}>Non</button>
    </dialog>
  )
}

function Reservations({ history, select, now }) {
  if (!history.data) return <Feedback {...history} />
  return <section className="grid">
    {!history.data.length && <p>Aucune demande de réservation.</p>}
    {history.data.map(slot => <article key={slot.bookingId}>
      <h3>{slot.name}</h3><p>{dateLabel(slot.day)} · {slot.start} – {slot.end}</p>
      <strong>{({ PENDING: 'En attente', APPROVED: 'Approuvée', REJECTED: 'Rejetée', CANCELLED: 'Annulée', EXPIRED: 'Expirée' })[slot.status]}</strong>
      {slot.reason && <p>{slot.reason}</p>}
      {['PENDING','APPROVED'].includes(slot.status) && slot.day + 'T' + slot.start > now &&
        <button onClick={() => select({ ...slot, room: { id: slot.room, name: slot.name } })}>Annuler</button>}
    </article>)}
  </section>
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
      <p className="availability-note">
        Du lundi au vendredi, de {time(data.open)} à {time(data.close)}. Choisissez un départ
        pour une heure ou renseignez les deux horaires pour une autre durée.
      </p>
      <div className="booking-calendar">
        <div className="booking-week">
          <button aria-label="Semaine précédente" disabled={!previous} onClick={() => pick(previous)}><ChevronLeft /></button>
          <strong aria-live="polite">{dateLabel(dates[0], { day: 'numeric', month: 'short' })} – {dateLabel(dates[4], { day: 'numeric', month: 'short', year: 'numeric' })}</strong>
          <button aria-label="Semaine suivante" disabled={!next} onClick={() => pick(next)}><ChevronRight /></button>
        </div>
        <button onClick={() => pick(first)}>Premier jour disponible</button>
        <label>Choisir une date
          <input type="date" min={first} max={last} value={day} onChange={e => pick(e.target.value)} />
        </label>
      </div>
      {dateError && <p role="alert">{dateError}</p>}
      <div className="dates booking-days">
        {dates.map(d => (
          <button key={d} disabled={d < first || d > last} aria-pressed={day === d} onClick={() => pick(d)}>
            {d === now.slice(0, 10) ? 'Auj.' : dateLabel(d, { weekday: 'short' })}
            <strong>{dateLabel(d, { day: 'numeric', month: 'short' })}</strong>
          </button>
        ))}
      </div>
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
      <section className="grid">
        {visible.map(({ room, hours }) => (
          <article className="room-card" key={room.id}>
            <div className="title">

              <div>
                <h3>{room.name}</h3>
                <small>
                  <MapPin />
                  {room.location}
                </small>
              </div>
            </div>
            <p className="details">
              <Users />
              {room.capacity} places {Object.keys(room.quantities || {}).length > 0 && ' · '}{types.data.filter(type => room.quantities?.[type.id]).map(type => type.name + ' × ' + room.quantities[type.id]).join(', ')}
            </p>
            <div className="hours">
              {hours.map((hour) => (
                <button
                  key={hour}
                  aria-label={room.name + ' à ' + (start || time(hour))}
                  onClick={() => select({ room, day, hour, start: start || clockTime(hour), end: end || clockTime(hour+1), groupSize: capacity, equipment: Object.fromEntries(Object.entries(needs).filter(([,n]) => n > 0)) })}
                >
                  {start || time(hour)}
                </button>
              ))}
            </div>
            {!hours.length && <small>Aucun créneau disponible pour vous.</small>}
          </article>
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

  const history = useResource(page === 'mine' ? '/api/v1/bookings/mine' : null)

  async function submit({ room, day, start, end, groupSize, equipment, bookingId }) {
    try {
      const message = bookingId
        ? await request('/api/v1/bookings/' + bookingId, { method: 'DELETE' })
        : await request('/api/v1/bookings', { method: 'POST', body: { room: room.id, day, start, end, groupSize, equipment } })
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
        <Reservations history={history} select={select} now={data.now} />
      )}
      {selection && <Confirm selection={selection} close={() => select(null)} submit={submit} />}
    </>
  )
}
