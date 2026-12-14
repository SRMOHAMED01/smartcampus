import React, { useEffect, useRef, useState } from 'react'
import {
  ArrowRight,
  Check,
  CalendarCheck,
  Clock3,
  MapPin,
  Monitor,
  Presentation,
  Users,
  X,
} from 'lucide-react'
import { calendar, matchingRooms } from '../planning'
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
      <h2 id="confirm">{room.name}</h2>
      <p>
        {room.location} · {room.capacity} places
      </p>
      <p>
        {dateLabel(day, { dateStyle: 'full' })}
        <br />
        {time(hour)} – {time(hour + 1)}
      </p>
      <button
        className="primary"
        disabled={busy}
        onClick={() => {
          setBusy(true)
          submit(selection)
        }}
      >
        {bookingId ? 'Annuler la réservation' : 'Confirmer la réservation'}
        <Check />
      </button>
    </dialog>
  )
}

function Reservations({ rooms, mine, select, navigate }) {
  return (
    <section className="grid">
      {!mine.length && (
        <div className="empty-panel">
          <CalendarCheck />
          <h2>Aucune réservation à venir</h2>
          <button className="primary" onClick={() => navigate('rooms')}>
            Trouver une salle <ArrowRight />
          </button>
        </div>
      )}
      {mine.map((slot) => {
        const room = rooms.find((r) => r.id === slot.room)
        return (
          <article key={slot.bookingId}>
            <span className="kicker">
              <Clock3 />
              {dateLabel(slot.day, { weekday: 'long', day: 'numeric', month: 'short' })} ·{' '}
              {time(slot.hour)} – {time(slot.hour + 1)}
            </span>
            <h3>{room.name}</h3>
            <p>{room.location}</p>
            <button className="cancel" onClick={() => select({ ...slot, room })}>
              Annuler
            </button>
          </article>
        )
      })}
    </section>
  )
}

function RoomSearch({ data, select, active }) {
  const {
    now,
    days,
    schedule: { rooms },
  } = data
  const dates = calendar(now, days)
  const [chosen, choose] = useState(null)
  const day = dates.includes(chosen)
    ? chosen
    : dates[Number(now.slice(11, 13)) >= data.close - 1 ? 1 : 0]
  const [capacity, setCapacity] = useState(1)
  const [equipment, setEquipment] = useState('')
  const [hour, setHour] = useState('')
  // Preserve the selected day and filters when visiting Mes réservations.
  if (!active) return null
  const visible = matchingRooms(data, day, { capacity, equipment, hour })

  return (
    <>
      <p className="availability-note">
        Créneaux d’une heure de {time(data.open)} à {time(data.close)} · Seuls les créneaux
        disponibles sont proposés.
      </p>
      <div className="dates">
        {dates.map((d, i) => (
          <button key={d} aria-pressed={day === d} onClick={() => choose(d)}>
            {i === 0 ? 'Auj.' : dateLabel(d, { weekday: 'short' })}
            <strong>{dateLabel(d, { day: 'numeric', month: 'short' })}</strong>
          </button>
        ))}
      </div>
      <div className="filters">
        <h2>
          {visible.length} salle{visible.length === 1 ? '' : 's'}
        </h2>
        <select
          aria-label="Heure de début"
          value={hour}
          onChange={(event) => setHour(event.target.value)}
        >
          <option value="">Toutes les heures</option>
          {Array.from({ length: data.close - data.open }, (_, i) => i + data.open).map((h) => (
            <option key={h} value={h}>
              {time(h)}
            </option>
          ))}
        </select>
        <select
          aria-label="Capacité minimale"
          value={capacity}
          onChange={(e) => setCapacity(Number(e.target.value))}
        >
          <option value="1">Toutes capacités</option>
          {[4, 6, 8, 10, 12].map((n) => (
            <option key={n} value={n}>
              {n} places et +
            </option>
          ))}
        </select>
        <select
          aria-label="Équipement"
          value={equipment}
          onChange={(e) => setEquipment(e.target.value)}
        >
          <option value="">Tout équipement</option>
          {[...new Set(rooms.map((r) => r.equipment))].map((e) => (
            <option key={e}>{e}</option>
          ))}
        </select>
      </div>
      {!visible.length && (
        <div className="feedback">
          Aucune salle pour ces critères.{' '}
          <button
            className="secondary"
            onClick={() => {
              setHour('')
              setCapacity(1)
              setEquipment('')
            }}
          >
            Effacer les filtres
          </button>
        </div>
      )}
      <section className="grid">
        {visible.map(({ room, hours }) => (
          <article key={room.id}>
            <div className="title">
              <div className="icon">
                {room.equipment === 'Écran' ? <Monitor /> : <Presentation />}
              </div>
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
              {room.capacity} places · {room.equipment}
            </p>
            <div className="hours">
              {hours.map((hour) => (
                <button
                  key={hour}
                  aria-label={room.name + ' à ' + time(hour)}
                  onClick={() => select({ room, day, hour })}
                >
                  {time(hour)}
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

  async function submit({ room, day, hour, bookingId }) {
    try {
      const message = bookingId
        ? await request('/api/v1/bookings/' + bookingId, { method: 'DELETE' })
        : await request('/api/v1/bookings', { method: 'POST', body: { room: room.id, day, hour } })
      setNotice({ message, failed: false })
    } catch (error) {
      setNotice({ message: error.message, failed: true })
    } finally {
      select(null)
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
        <Reservations rooms={data.schedule.rooms} mine={mine} select={select} navigate={navigate} />
      )}
      {selection && <Confirm selection={selection} close={() => select(null)} submit={submit} />}
    </>
  )
}
