import React, { useEffect, useState } from 'react'
import {
  FolderOpen, UserRound, Menu, X,
  CalendarCheck,
  CalendarDays,
  ClipboardList,
  DoorOpen,
  LayoutDashboard,
  LogOut,
  Megaphone,
  GraduationCap,
  CalendarClock,
  Users,
} from 'lucide-react'
import Brand from '../shared/Brand'
import Feedback from '../shared/Feedback'
import { request, sessionExpired, sessionPath } from '../shared/api'
import { useResource } from '../shared/useResource'
import { dateLabel, initials, roles } from '../shared/format'
import { routes, resolvePage } from '../routes'
import { upcomingBookings } from '../planning'
import Dashboard from './Dashboard'
import Login from './Login'
import Week from './Week'
import Grades from './Grades'
import Rooms from './Rooms'
import Exams from './Exams'
import NotificationBell from './NotificationBell'
import StudentGrades from './StudentGrades'
import Justifications from './Justifications'
import StudentAbsences from './StudentAbsences'
import Materials from './Materials'
import Profile from './Profile'
import Management from './Management'
import Admin from './Admin'
import Assistant from '../shared/Assistant'
import './campus.css'
import './portal.css'

function navigationFor(role) {
  if (role === 'ETUDIANT') {
    return [
      ['dashboard', LayoutDashboard, 'Tableau de bord'],
      ['week', CalendarDays, 'Emploi du temps'],
      ['exams', GraduationCap, 'Examens'],
      ['grades', ClipboardList, 'Mes notes'],
      ['attendance', Users, 'Mes absences'],
      ['rooms', DoorOpen, 'Salles'],
      ['mine', CalendarCheck, 'Mes réservations'],
    ]
  }
  if (role === 'PROFESSEUR') {
    return [
      ['dashboard', LayoutDashboard, 'Tableau de bord'],
      ['week', CalendarDays, 'Emploi du temps'],
      ['attendance', Users, 'Absences'],
      ['grades', ClipboardList, 'Gérer les notes'],
      ['rooms', DoorOpen, 'Salles d’étude'],
      ['mine', CalendarCheck, 'Mes réservations'],
    ]
  }
  if (role === 'ADMINISTRATEUR') {
    return [
      ['dashboard', LayoutDashboard, 'Tableau de bord'],
      ['week', CalendarDays, 'Emploi du temps'],
      ['exams', GraduationCap, 'Examens'],
      ['attendance', Users, 'Justificatifs'],
      ['students', Users, 'Administration'],
      ['announcements', Megaphone, 'Annonces'],
      ['meetings', CalendarClock, 'Réunions'],
      ['roomBookings', DoorOpen, 'Réservations de salles'],
    ]
  }
  return [['dashboard', LayoutDashboard, 'Tableau de bord']]
}

function Portal({ user, page, navigate }) {
  const [menu, toggle] = useState(false)
  const [logoutError, setLogoutError] = useState('')
  async function logout() {
    try {
      await request('/logout', { method: 'POST' })
      location.replace('/campus')
    } catch (error) {
      setLogoutError(error.message)
    }
  }

  const navigation = [...navigationFor(user.role), ['profile', UserRound, 'Mon profil']]
  if (user.role !== 'ADMINISTRATEUR') navigation.splice(2, 0, ['materials', FolderOpen, 'Supports de cours'])
  const title = navigation.find(([key]) => key === page)?.[2] || 'Tableau de bord'
  const showRooms = page === 'mine' || page === 'rooms'
  const rooms = useResource(
    user.role === 'ADMINISTRATEUR' ? null : '/api/v1/rooms',
    { interval: 60000, refreshKey: showRooms },
  )
  const mine = rooms.data ? upcomingBookings(rooms.data) : []

  useEffect(() => {
    document.title = title + ' · SmartCampus'
  }, [title])

  function follow(event, key) {
    if (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return
    event.preventDefault()
    toggle(false)
    navigate(key)
  }

  return (
    <div className="portal" onKeyDown={event => { if (event.key === 'Escape') toggle(false) }}>
      <aside id="portal-menu" className={menu ? 'rail expanded' : 'rail'}>
        <Brand />
        <small>Espace {roles[user.role]}</small>
        <nav aria-label="Mon espace">
          {navigation.map(([key, Icon, label]) => (
            <a
              key={key}
              href={routes[key]}
              aria-current={page === key ? 'page' : undefined}
              onClick={(event) => follow(event, key)}
            >
              <Icon />
              {label}
              {key === 'mine' && rooms.data && <b>{mine.length}</b>}
            </a>
          ))}
        </nav>
      </aside>
      {menu && <button className="veil" aria-label="Fermer le menu" onClick={() => toggle(false)} />}
      <header className="portal-top">
        <div className="wrap">
          <button className="mobile-menu icon-button" aria-label="Menu" aria-controls="portal-menu"
            aria-expanded={menu} onClick={() => toggle(!menu)}>{menu ? <X /> : <Menu />}</button>
          <span className="wordmark">SmartCampus</span>
          {user.role === 'ADMINISTRATEUR' && <a className="text-link" href="/swagger-ui/index.html">API</a>}
          <NotificationBell />
          <div className="account">
            <span className="avatar">{initials(user.name)}</span>
            <div>
              <strong>{user.name}</strong>
              <small>{roles[user.role]}</small>
            </div>
          </div>
          <button onClick={logout} className="icon-button" aria-label="Déconnexion" title="Déconnexion">
            <LogOut />
          </button>
        </div>
      </header>
      <main className="wrap">
        {logoutError && <p role="alert">{logoutError}</p>}
        <div className="page-title">
          <div>

            <h1>{page === 'dashboard' ? 'Bonjour, ' + user.name.split(' ')[0] : title}</h1>
          </div>
          <span>
            <CalendarDays />
            {dateLabel(user.now.slice(0, 10), { dateStyle: 'full' })}
          </span>
        </div>
        {page === 'dashboard' && (
          <Dashboard
            user={user}
            bookingCount={rooms.data ? mine.length : '—'}
            navigate={navigate}
          />
        )}
        {page === 'attendance' && user.role !== 'ETUDIANT' && <Justifications review />}
        {page === 'materials' && <Materials key={location.hash} teacher={user.role === 'PROFESSEUR'} />}
        {page === 'profile' && <Profile user={user} />}
        {page === 'attendance' && user.role === 'ETUDIANT' && <StudentAbsences />}
        {(page === 'week' || (page === 'attendance' && user.role === 'PROFESSEUR')) && (
          <Week
            key={page}
            role={user.role}
            attendance={page === 'attendance'}
            now={user.now.slice(0, 16)}
          />
        )}
        {page === 'grades' && (user.role === 'ETUDIANT' ? <StudentGrades /> : <Grades teacher />)}
        {page === 'exams' && <Exams now={user.now} />}
        {['students', 'announcements', 'meetings'].includes(page) && (
          <Management initial={page} />
        )}
        {page === 'roomBookings' && (
          <Admin />
        )}
        {showRooms &&
          (rooms.data ? (
            <Rooms
              data={rooms.data}
              refresh={rooms.reload}
              mine={mine}
              page={page}
              navigate={navigate}
            />
          ) : (
            <Feedback {...rooms} />
          ))}
        <footer>SmartCampus · Données de démonstration · Heure de Casablanca</footer>
      </main>
    </div>
  )
}

export default function Workspace({ url, navigate }) {
  const [expired, setExpired] = useState(false)
  const session = useResource(expired ? null : sessionPath, { interval: 60000 })
  const signedIn = !!session.data
  const page = signedIn ? resolvePage(url, session.data.role) : null

  useEffect(() => {
    if (!page || url.pathname === routes[page]) return
    const samePage = url.pathname === routes[page] + '/'
    history.replaceState(null, '', routes[page] + (samePage ? url.search + url.hash : ''))
    window.dispatchEvent(new Event('popstate'))
  }, [page, url.pathname, url.search, url.hash])

  useEffect(() => {
    function expire() {
      if (signedIn) setExpired(true)
    }
    function restore(event) {
      if (event.persisted) location.reload()
    }
    window.addEventListener(sessionExpired, expire)
    window.addEventListener('pageshow', restore)
    return () => {
      window.removeEventListener(sessionExpired, expire)
      window.removeEventListener('pageshow', restore)
    }
  }, [signedIn])

  function refresh() {
    setExpired(false)
    session.reload()
  }

  if (expired || session.data === null) return <><Login expired={expired} refresh={refresh} /><Assistant /></>
  if (!signedIn)
    return (
      <main className="wrap">
        <Feedback {...session} />
      </main>
    )
  const user = session.data
  return <>
    <Portal key={user.id} user={user} page={page} navigate={navigate} />
    <Assistant key={user.id + user.role} role={user.role} />
  </>
}
