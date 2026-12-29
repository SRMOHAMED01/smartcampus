import './agenda.css'
import React from 'react'
import { Clock3, MapPin, ArrowUpRight, BookOpen, CalendarDays, ClipboardCheck, DoorOpen, GraduationCap, Users, Megaphone } from 'lucide-react'
import { dateLabel } from '../shared/format'
import { useResource } from '../shared/useResource'
import Feedback from '../shared/Feedback'

function Agenda({ user, navigate }) {
  const current = useResource('/api/v1/week/0')
  const next = useResource('/api/v1/week/1')
  const lessons = [...(current.data || []), ...(next.data || [])]
    .filter(row => row.date + 'T' + row.fin.slice(0,5) > user.now.slice(0, 16))
    .sort((a,b) => (a.date + a.debut).localeCompare(b.date + b.debut))
  const unique = new Map(lessons.map(row => [row.date + '-' + row.id, row]))
  const [first, ...later] = unique.values()
  const today = first?.date === user.now.slice(0,10)
  const live = today && first.debut.slice(0,5) <= user.now.slice(11,16)
  return <article className="desk-card">
    <div className="desk-heading"><h2>{user.role === 'PROFESSEUR' ? 'Mes enseignements' : 'Mon agenda'}</h2>
      <button className="text-link" onClick={() => navigate('week')}>Planning <ArrowUpRight /></button>
    </div>
    {(!current.data || !next.data) && <Feedback {...(!current.data ? current : next)} />}
    {current.data && next.data && !unique.size && <p>Aucune séance prévue cette semaine ni la suivante.</p>}
    {first && <section className="lesson-focus">
      <div><b>{live ? 'En cours' : 'Prochaine séance'}</b>
        <time dateTime={first.date}>{today ? 'Aujourd’hui' : dateLabel(first.date, {weekday:'long',day:'numeric',month:'long'})}</time>
      </div>
      <h3>{first.intitule}</h3>
      <p>{[first.type_seance, first.groupe, first.prof].filter(Boolean).join(' · ')}</p>
      <div className="lesson-meta"><span><Clock3 />{first.debut.slice(0,5)} – {first.fin.slice(0,5)}</span>
        {first.salle && <span><MapPin />{first.salle}</span>}
      </div>
    </section>}
    {later.slice(0,3).map(row =>
      <div className="agenda-line" key={row.date + row.id}>
        <time>{dateLabel(row.date,{weekday:'short',day:'numeric',month:'short'})}<strong>{row.debut} – {row.fin}</strong></time>
        <div><strong>{row.intitule}</strong><p>{[row.type_seance,row.groupe,row.prof].filter(Boolean).join(' · ')}</p></div>
        <b>{row.salle}</b>
      </div>)}
  </article>
}

function ReviewQueue({ bookings, proofs, navigate }) {
  const [filter, setFilter] = React.useState('')
  const items = [
    ...(bookings.data || []).map(row => [row.room, [row.requester, dateLabel(row.day), row.purpose].filter(Boolean).join(' · '), 'roomBookings']),
    ...(proofs.data || []).filter(row => row.status === 'PENDING')
      .map(row => ['Justificatif · séance ' + row.session, row.fileName, 'attendance']),
  ]
  const filtered = items.filter(([, , page]) => !filter || filter === page)
  return <article className="desk-card review-queue">
    <div className="desk-heading"><h2>Demandes à traiter</h2>
      <select aria-label="Filtrer les demandes" value={filter} onChange={e => setFilter(e.target.value)}>
        <option value="">Toutes les demandes</option>
        <option value="roomBookings">Réservations</option>
        <option value="attendance">Justificatifs</option>
      </select>
    </div>
    {(!bookings.data || !proofs.data) && <Feedback {...(!bookings.data ? bookings : proofs)} />}
    {bookings.data && proofs.data && !filtered.length && <p className="review-clear"><ClipboardCheck /> Aucune demande en attente.</p>}
    {filtered.slice(0,6).map(([label, detail, page], index) =>
      <button key={index} className="course-link" onClick={() => navigate(page)}>
        <b>{page === 'roomBookings' ? <DoorOpen /> : <ClipboardCheck />}</b>
        <span>{label}<small>{detail}</small></span><ArrowUpRight />
      </button>)}
  </article>
}

export default function Dashboard({ user, bookingCount, navigate }) {
  const admin = user.role === 'ADMINISTRATEUR'
  const teacher = user.role === 'PROFESSEUR'
  const dashboard = useResource('/api/v1/dashboard')
  const requests = useResource(admin ? '/api/v1/admin/room-bookings?status=PENDING' : null)
  const proofs = useResource(admin || teacher ? '/api/v1/absences/justifications' : null)
  const grades = useResource(teacher ? '/api/v1/grades' : null)
  if (!dashboard.data) return <Feedback {...dashboard} />
  const { courses, exams, announcements, meetings = [], users = [] } = dashboard.data
  const pending = proofs.data?.filter(row => row.status === 'PENDING').length
  const upcoming = [...exams, ...meetings].filter(item => item.date + 'T' + item.fin > user.now.slice(0,16))
    .sort((a,b) => (a.date + a.debut).localeCompare(b.date + b.debut))
  const stats = admin ? [
    [Users, 'Comptes', users.length, 'students'],
    [DoorOpen, 'Réservations à traiter', requests.data?.length, 'roomBookings'],
    [ClipboardCheck, 'Justificatifs en attente', pending, 'attendance'],
  ] : teacher ? [
    [BookOpen, 'Cours enseignés', courses.length, 'materials'],
    [GraduationCap, 'Notes finales à saisir', grades.data?.filter(row => row.grades.result == null).length, 'grades'],
    [ClipboardCheck, 'Justificatifs en attente', pending, 'attendance'],
  ] : [
    [BookOpen, 'Mes cours', courses.length, 'materials'],
    [GraduationCap, 'Examens à venir', upcoming.length, 'exams'],
    [DoorOpen, 'Réservations à venir', bookingCount, 'mine'],
  ]
  const actions = admin ? [
    [Megaphone, 'Gérer les annonces', 'announcements'],
    [CalendarDays, 'Planifier une réunion', 'meetings'],
    [GraduationCap, 'Gérer les examens', 'exams'],
  ] : teacher ? [
    [ClipboardCheck, 'Faire l’appel', 'attendance'],
    [BookOpen, 'Publier un support', 'materials'],
    [DoorOpen, 'Réserver une salle', 'rooms'],
  ] : []
  return <div className={admin ? 'desk admin-desk' : 'desk'}>
    {admin && <section className="admin-overview">
      <div><span>Administration · ENSA Khouribga</span><h2>Gestion du campus</h2></div>
      <div>
        <a href="/etudiants#rooms"><DoorOpen /> Salles</a>
        <a href="/etudiants#equipment"><ClipboardCheck /> Équipements</a>
      </div>
    </section>}
    <div className="desk-stats">
      {stats.map(([Icon,label,count,page]) => <button key={page} onClick={() => navigate(page)}>
        <Icon /><span>{label}<strong>{count ?? '—'}</strong></span><ArrowUpRight />
      </button>)}
    </div>
    {!!actions.length && <nav className="desk-actions" aria-label="Accès rapides">
      {actions.map(([Icon,label,page]) => <button key={page} onClick={() => navigate(page)}>
        <Icon />{label}<ArrowUpRight />
      </button>)}
    </nav>}
    <div className="desk-columns">
      <div>
        {admin ? <ReviewQueue bookings={requests} proofs={proofs} navigate={navigate} />
          : <Agenda user={user} navigate={navigate} />}
        <article className="desk-card">
          <div className="desk-heading"><h2>{admin ? 'Catalogue des cours' : 'Mes cours'}</h2>
            <button className="text-link" onClick={() => admin ? location.assign('/etudiants#courses') : navigate('materials')}>
              {admin ? 'Administration' : 'Bibliothèque'} <ArrowUpRight />
            </button>
          </div>
          {!courses.length && <p>Aucun cours associé.</p>}
          {courses.map(course => <a className="course-link" key={course.id}
            href={admin ? '/etudiants#courses' : '/supports#' + course.id}>
            <b>{course.code}</b><span>{course.intitule}<small>{[course.filiere,course.semestre,course.prof].filter(Boolean).join(' · ')}</small></span>
            <ArrowUpRight />
          </a>)}
        </article>
      </div>
      <div>
        <article className="desk-card diary">
          <h2><CalendarDays /> {admin ? 'Agenda de l’école' : teacher ? 'Réunions et examens' : 'Examens à venir'}</h2>
          {!upcoming.length && <p>Aucune échéance programmée.</p>}
          {!admin && !teacher && <button className="text-link" onClick={() => navigate('exams')}>
            Tous les examens <ArrowUpRight />
          </button>}
          {upcoming.slice(0,4).map(item => <div key={(item.titre ? 'm' : 'e') + item.id}>
            <small>{dateLabel(item.date)} · {item.debut} – {item.fin}</small>
            <strong>{item.titre || item.intitule}</strong><p>{[item.salle,item.groupe,item.participants].filter(Boolean).join(' · ')}</p>
            {item.description && <p>{item.description}</p>}
          </div>)}
        </article>
        <article className="desk-card diary">
          <h2><Megaphone /> Annonces <span className="notice-count">{announcements.length}</span></h2>
          {!announcements.length && <p>Aucune annonce.</p>}
          {announcements.map((item,index) => <details className="desk-notice" key={item.id} open={index === 0}>
            <summary><span>{item.titre}<small>{dateLabel(item.date)} · {item.auteur || 'Administration'}</small></span></summary>
            <p>{item.contenu}</p>
          </details>)}
        </article>
      </div>
    </div>
  </div>
}
