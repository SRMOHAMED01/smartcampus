import React, { useEffect, useState } from 'react'
import {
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
import './campus.css'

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
  const [logoutError, setLogoutError] = useState('')
  async function logout() {
    try {
      await request('/logout', { method: 'POST' })
      location.replace('/campus')
    } catch (error) {
      setLogoutError(error.message)
    }
  }

  const navigation = [...navigationFor(user.role), ['profile', Users, 'Mon profil']]
  if (user.role !== 'ADMINISTRATEUR') navigation.push(['materials', ClipboardList, 'Supports de cours'])
  const title = navigation.find(([key]) => key === page)?.[2] || 'Tableau de bord'
  const showRooms = page === 'mine' || page === 'rooms'
  const rooms = useResource(
    '/api/v1/rooms',
    { interval: 60000, refreshKey: showRooms },
  )
  const mine = rooms.data ? upcomingBookings(rooms.data) : []

  useEffect(() => {
    document.title = title + ' · SmartCampus'
  }, [title])

  function follow(event, key) {
    if (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return
    event.preventDefault()
    navigate(key)
  }

  return (
    <div className="portal">
      <header className="portal-top">
        <div className="wrap">
          <Brand />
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
            <span className="kicker">Espace {roles[user.role]}</span>
            <h1>{title}</h1>
          </div>
          <span>
            <CalendarDays />
            {dateLabel(user.now.slice(0, 10), { dateStyle: 'full' })}
          </span>
        </div>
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
        {page === 'dashboard' && (
          <Dashboard
            user={user}
            bookingCount={rooms.data ? mine.length : '—'}
            navigate={navigate}
          />
        )}
        {page === 'attendance' && user.role !== 'ETUDIANT' && <Justifications review />}
        {page === 'materials' && <Materials teacher={user.role === 'PROFESSEUR'} />}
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
        {page === 'exams' && <Exams />}
        {['students', 'announcements', 'meetings'].includes(page) && <Management key={page} initial={page} />}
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

  if (expired || session.data === null) return <Login expired={expired} refresh={refresh} />
  if (!signedIn)
    return (
      <main className="wrap">
        <Feedback {...session} />
      </main>
    )
  const user = session.data
  return <Portal key={user.id} user={user} page={resolvePage(url, user.role)} navigate={navigate} />
}
