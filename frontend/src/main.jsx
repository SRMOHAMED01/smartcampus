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
import Grades from './Grades'
import Campus from './Campus'
import { calendar, available, future } from './planning'
import './style.css'
import University from './University'
import { routes, resolvePage } from './routes'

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
        <a href="/">{brand}</a>
        <h1>
          ENSA
          <br />
          Khouribga
        </h1>
        <Campus />
      </aside>
      <form onSubmit={login}>
        <span className="eyebrow">
          <GraduationCap /> Université Sultan Moulay Slimane
        </span>
        <h2>Bienvenue</h2>
        <p>Connectez-vous avec votre compte universitaire pour consulter votre emploi du temps, suivre les absences et réserver une salle.</p>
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

function Week({role, now, attendance}) {
  const [offset, setOffset] = useState(0)
  function move(next) {
    if (next !== offset) {
      setRows([])
      setOffset(next)
    }
  }
  const [rows, setRows] = useState([])
  const [busy, setBusy] = useState(true)
  const [error, fail] = useState('')
  const [revision, reload] = useState(0)
  const pending = useRef(false)
  useEffect(() => {
    if (pending.current) return
    let active = true
    setBusy(true)
    fail('')
    fetch('/api/v1/week/' + offset).then(res => {
      if (!res.ok) throw new Error()
      return res.json()
    }).then(data => { if (active) setRows(data) })
      .catch(() => { if (active) { setRows([]); fail('Emploi du temps indisponible.') } })
      .finally(() => { if (active) setBusy(false) })
    return () => { active = false }
  }, [offset, revision, now])
  async function mark(row, status) {
    pending.current = true
    setBusy(true)
    fail('')
    try {
      const res = await fetch('/api/v1/attendance', {
        method:'POST', headers:{...headers,'Content-Type':'application/json'},
        body:JSON.stringify({session:row.id, student:row.student,date:row.date,status})
      })
      if (!res.ok) throw new Error()
      setRows(list => list.map(item => item === row ? {...item,status} : item))
    } catch {
      fail('Enregistrement impossible. Vérifiez la feuille d’appel.')
    } finally { pending.current = false; setBusy(false) }
  }
  const sessions = new Map()
  for (const row of rows) {
    if (!sessions.has(row.id)) sessions.set(row.id, [])
    sessions.get(row.id).push(row)
  }
  const monday = new Date(now.slice(0,10)+'T12:00:00Z')
  monday.setUTCDate(monday.getUTCDate()+offset*7-(monday.getUTCDay()+6)%7)
  return <section className="week">
    <div className="weekbar">
      <h2>Semaine du {dateLabel(monday.toISOString().slice(0,10),{dateStyle:'long'})}</h2>
      <button disabled={busy || offset <= -52} onClick={()=>move(offset-1)}>← Précédente</button>
      <button disabled={busy} onClick={()=>move(0)}>Cette semaine</button>
      <button disabled={busy || offset >= 52} onClick={()=>move(offset+1)}>Suivante →</button>
    </div>
    {error && <p role="alert">{error} <button onClick={()=>reload(revision+1)}>Réessayer</button></p>}
    {!rows.length && !error && <p>{busy?'Chargement…':'Aucune séance pour ce profil.'}</p>}
    {[...sessions.values()].map(group=>{
      const r=group[0]
      return <div className="lesson" key={r.id}>
        <div><strong>{dateLabel(r.date,{weekday:'long',day:'numeric',month:'short'})}</strong><br/>{r.debut} – {r.fin}</div>
        <div><strong>{r.intitule} · {r.type_seance}</strong><br/>{r.filiere} {r.groupe} · {r.prof || 'Enseignant à préciser'}</div>
        <strong>{r.salle}</strong>
        {role==='ETUDIANT' && <span className="mark">{r.status || (r.started?'Appel en attente':'À venir')}</span>}
        {role==='PROFESSEUR' && <details open={attendance}>
          <summary>Gérer les absences · {group.filter(x=>x.status==='Absent').length} absence(s)</summary>
          {!r.started && <p>Saisie disponible au début de la séance.</p>}
          {!r.student ? <p>Aucun étudiant inscrit.</p> : group.map(x=><label key={x.student}>
            {x.name} · {x.classe} · n° {x.student}
            <select disabled={busy || !r.started} value={x.status || ''} onChange={e=>mark(x,e.target.value)}>
              <option disabled value="">Non renseigné</option>
              <option>Présent</option><option>Absent</option><option>Justifié</option>
            </select>
          </label>)}
        </details>}
      </div>
    })}
  </section>
}

const school = 'http://ensak.usms.ac.ma/ensak/'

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
  const teacher = data.role === 'PROFESSEUR'
  const academic = teacher || data.role === 'ETUDIANT'
  const [page, setPage] = useState(() => resolvePage(location, data.role))
  useEffect(() => {
    function sync() {
      setPage(resolvePage(location, data.role))
      select(null)
      notify('')
    }
    window.addEventListener('popstate', sync)
    window.addEventListener('hashchange', sync)
    return () => {
      window.removeEventListener('popstate', sync)
      window.removeEventListener('hashchange', sync)
    }
  }, [data.role])
  const timetable = page === 'week' || page === 'attendance'
  const title = {week:'Emploi du temps', attendance:'Absences', grades:'Notes et absences'}[page] || 'Salles d’étude'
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
    setPage(value)
    if (location.pathname !== routes[value] || location.hash) history.pushState(null, '', routes[value])
    notify('')
    refresh()
  }
  return (
    <>
      <header>
        <div className="wrap bar">
          <a href="/" aria-label="Accueil ENSAK">{brand}</a>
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
            <BookOpen /> ENSA Khouribga
          </span>
          <h1>{title}</h1>
          <p>{page === 'grades' ? 'Résultats sur 20 · Démonstration' : timetable ? 'Planning de démonstration' : 'Créneaux de 1 h · 8 h à 18 h'} · Heure de Casablanca</p>
          <Campus />
        </section>
        <nav>
          <button aria-pressed={page === 'week'} onClick={()=>tab('week')}><BookOpen/> Emploi du temps</button>
          {teacher && <button aria-pressed={page === 'attendance'} onClick={() => tab('attendance')}>
            <Users /> Absences
          </button>}
          {academic && <button aria-pressed={page === 'grades'} onClick={() => tab('grades')}>
            <GraduationCap /> {teacher ? 'Gérer les notes' : 'Mes notes et absences'}
          </button>}
          <button aria-pressed={page === 'rooms'} onClick={() => tab('rooms')}>
            <DoorOpen /> Salles
          </button>
          <button aria-pressed={page === 'mine'} onClick={() => tab('mine')}>
            <CalendarCheck /> Mes réservations <b>{mine.length}</b>
          </button>
        </nav>
        {page === 'week' && <div className="school">
          <a href={school}>ENSA Khouribga</a>
          <a href={school+'emplois-du-temps/'}>Horaires officiels</a>
          <a href={school+'cycle-ingenieur/'}>Cycle ingénieur · GE, GI, GPEE, GRT, IID</a>
          <a href={school+'professeurs-ensak-2/'}>Annuaire des professeurs</a>
          <a href="mailto:contact.ensak@usms.ma">contact.ensak@usms.ma</a>
        </div>}
        {message && (
          <div role="status">
            {message}
            <button aria-label="Fermer" onClick={() => notify('')}>
              <X />
            </button>
          </div>
        )}
        {page === 'grades' ? <Grades teacher={teacher} /> : timetable ?
          <Week role={data.role} attendance={page === 'attendance'} now={now.slice(0,16)}/> : page === 'mine' ? (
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
  return data ? <Planner key={data.role + data.name} data={data} refresh={refresh} /> : <Login refresh={refresh} />
}

const publicPage = ['/', '/index.html'].includes(location.pathname) &&
  !['#notes', '#absences'].includes(location.hash)
createRoot(document.getElementById('root')).render(publicPage ? <University /> : <App />)
