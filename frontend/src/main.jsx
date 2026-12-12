import React, { useEffect, useRef, useState } from 'react'
import { createRoot } from 'react-dom/client'
import {
  ArrowRight,
  BookOpen,
  CalendarCheck,
  Check,
  Clock3,
  DoorOpen,
  GraduationCap,
  LayoutDashboard,
  LogOut,
  MapPin,
  Monitor,
  Presentation,
  Users,
  X,
} from 'lucide-react'
import Campus from './Campus'
import { calendar, available, future } from './planning'
import './style.css'

const headers = { 'X-SmartCampus': '1' }
const roles = { ETUDIANT: 'etudiant', PROFESSEUR: 'professeur', ADMINISTRATEUR: 'admin' }
const dateLabel = (day, options) =>
  new Date(day + 'T12:00:00Z').toLocaleDateString('fr-FR', { ...options, timeZone: 'UTC' })
const time = (h) => String(h).padStart(2, '0') + 'h00'
const brand = (
  <strong className="brand">
    <GraduationCap size={36} />
    SmartCampus
  </strong>
)

function Login({ refresh }) {
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  async function login(event) {
    event.preventDefault()
    setBusy(true)
    try {
      const body = new URLSearchParams(new FormData(event.currentTarget))
      const res = await fetch('/login', { method: 'POST', headers, body })
      if (res.status === 204) await refresh()
      else
        setError(
          res.status === 401
            ? 'Adresse ou mot de passe incorrect.'
            : 'Connexion indisponible. Réessayez plus tard.',
        )
    } catch {
      setError('Impossible de joindre le campus.')
    } finally {
      setBusy(false)
    }
  }
  return (
    <main className="login">
      <aside>
        {brand}
        <h1>
          Un espace pour
          <br />
          vos idées.
        </h1>
        <Campus />
      </aside>
      <form onSubmit={login}>
        <span className="eyebrow">
          <DoorOpen /> Salles d’étude
        </span>
        <h2>Bienvenue</h2>
        <p>Connectez-vous avec votre compte universitaire pour réserver une salle.</p>
        <label>
          Adresse universitaire
          <input
            name="email"
            type="email"
            autoComplete="username"
            placeholder="prenom.nom@usms.ac.ma"
            required
          />
        </label>
        <label>
          Mot de passe
          <input
            name="password"
            type="password"
            autoComplete="current-password"
            placeholder="••••••••"
            required
          />
        </label>
        {error && <p role="alert">{error}</p>}
        <button className="primary" disabled={busy}>
          {busy ? 'Connexion…' : 'Se connecter'}
          <ArrowRight />
        </button>
      </form>
    </main>
  )
}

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
      <button className="exit" aria-label="Fermer" onClick={close} disabled={busy}>
        <X />
      </button>
      <span className="eyebrow">{bookingId ? 'Annulation' : 'Réservation'}</span>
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

function Planner({ data, refresh }) {
  const {
    now,
    days,
    schedule: { rooms, slots },
  } = data
  const dates = calendar(now, days)
  const [chosen, choose] = useState(null)
  const day = dates.includes(chosen)
    ? chosen
    : dates[Number(now.slice(11, 13)) >= data.close - 1 ? 1 : 0]
  const [capacity, setCapacity] = useState(1)
  const [equipment, setEquipment] = useState('')
  const [personal, setPersonal] = useState(false)
  const [selection, select] = useState(null)
  const [message, notify] = useState('')
  const mine = slots.filter((s) => s.bookingId && future(now, s.day, s.hour))
  const visible = rooms.filter(
    (r) => r.capacity >= capacity && (!equipment || r.equipment === equipment),
  )
  async function submit({ room, day, hour, bookingId }) {
    try {
      const res = await fetch('/api/v1/bookings' + (bookingId ? '/' + bookingId : ''), {
        method: bookingId ? 'DELETE' : 'POST',
        headers: { ...headers, 'Content-Type': 'application/json' },
        body: bookingId ? undefined : JSON.stringify({ room: room.id, day, hour }),
      })
      notify(await res.json())
    } catch {
      notify('Réponse indisponible. Vérifiez vos réservations.')
    }
    select(null)
    await refresh()
  }
  function tab(value) {
    setPersonal(value)
    notify('')
    refresh()
  }
  return (
    <>
      <header>
        <div className="wrap bar">
          {brand}
          <a href={'/dashboard/' + roles[data.role]}>
            <LayoutDashboard /> Tableau de bord
          </a>
          <span className="user">{data.name}</span>
          <a href="/logout" aria-label="Déconnexion" title="Déconnexion">
            <LogOut />
          </a>
        </div>
      </header>
      <main className="wrap">
        <section className="hero">
          <span className="eyebrow">
            <BookOpen /> Campus USMS
          </span>
          <h1>Salles d’étude</h1>
          <p>Créneaux de 1 h · 8 h à 18 h · Heure de Casablanca</p>
          <Campus />
        </section>
        <nav>
          <button aria-pressed={!personal} onClick={() => tab(false)}>
            <DoorOpen /> Explorer
          </button>
          <button aria-pressed={personal} onClick={() => tab(true)}>
            <CalendarCheck /> Mes réservations <b>{mine.length}</b>
          </button>
        </nav>
        {message && (
          <div role="status">
            {message}
            <button aria-label="Fermer" onClick={() => notify('')}>
              <X />
            </button>
          </div>
        )}
        {personal ? (
          <section className="grid">
            {!mine.length && <p>Aucune réservation à venir.</p>}
            {mine.map((slot) => {
              const room = rooms.find((r) => r.id === slot.room)
              return (
                <article key={slot.bookingId}>
                  <span className="eyebrow">
                    <Clock3 />
                    {dateLabel(slot.day, { weekday: 'long', day: 'numeric', month: 'short' })} ·{' '}
                    {time(slot.hour)}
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
        ) : (
          <>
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
            {!visible.length && <p>Aucune salle ne correspond à ces critères.</p>}
            <section className="grid">
              {visible.map((room) => {
                const hours = available(data, day, room.id)
                return (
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
                )
              })}
            </section>
          </>
        )}
        {selection && <Confirm selection={selection} close={() => select(null)} submit={submit} />}
      </main>
    </>
  )
}

function App() {
  const [data, setData] = useState()
  const [failed, setFailed] = useState(false)
  const request = useRef(0)
  async function refresh() {
    const id = ++request.current
    try {
      const res = await fetch('/api/v1/rooms')
      if (!res.ok && res.status !== 401) throw new Error()
      const next = res.ok ? await res.json() : null
      if (
        next &&
        (!next.schedule ||
          !Array.isArray(next.schedule.rooms) ||
          !Array.isArray(next.schedule.slots))
      ) {
        throw new Error()
      }
      if (id === request.current) {
        setFailed(false)
        setData(next)
      }
    } catch {
      if (id === request.current) setFailed(true)
    }
  }
  useEffect(() => {
    refresh()
  }, [])
  useEffect(() => {
    if (!data) return
    const timer = setInterval(refresh, 60000)
    return () => clearInterval(timer)
  }, [!!data])
  if (failed)
    return (
      <main className="wrap">
        <p role="alert">Service indisponible.</p>
        <button className="primary" onClick={refresh}>
          Réessayer
        </button>
      </main>
    )
  if (data === undefined) return <p role="status">Chargement…</p>
  return data ? <Planner data={data} refresh={refresh} /> : <Login refresh={refresh} />
}

createRoot(document.getElementById('root')).render(<App />)
