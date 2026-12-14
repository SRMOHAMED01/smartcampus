import React, { useState } from 'react'
import {
  ArrowRight,
  BookOpen,
  CalendarDays,
  CalendarClock,
  Megaphone,
  Search,
  Users,
} from 'lucide-react'
import { dateLabel, roles, normalize } from '../shared/format'
import { useResource } from '../shared/useResource'
import Feedback from '../shared/Feedback'

function Panel({ title, icon: Icon, children, action }) {
  return (
    <section className="panel">
      <div className="panel-title">
        <Icon />
        <h2>{title}</h2>
        {action}
      </div>
      {children}
    </section>
  )
}

function Events({ items, today }) {
  return items.length ? (
    items.map((event) => (
      <div className="listing" key={event.id}>
        <strong>{event.intitule || event.titre}</strong>
        <span>
          {event.type?.replaceAll('_', ' ') || event.prof} · {event.salle} {event.groupe}
        </span>
        <p>
          {dateLabel(event.date)} · {event.debut} – {event.fin} {event.date < today && '· Passé'}
        </p>
        {event.description && <p>{event.description}</p>}
        {event.participants && <small>{event.participants}</small>}
      </div>
    ))
  ) : (
    <p>Aucun événement programmé.</p>
  )
}

function Accounts({ users }) {
  const [query, search] = useState('')
  const term = normalize(query.trim())
  const matches = users.filter((u) =>
    normalize([u.name, u.email, u.groupe, u.filiere, roles[u.role]].join(' ')).includes(term),
  )
  return (
    <Panel icon={Users} title="Utilisateurs">
      <label className="search">
        <Search />
        <input
          type="search"
          aria-label="Rechercher un utilisateur"
          placeholder="Nom, adresse, rôle ou groupe"
          value={query}
          onChange={(e) => search(e.target.value)}
        />
      </label>
      {matches.map((u) => (
        <div key={u.id} className="listing">
          <strong>
            {u.name} · {roles[u.role]}
          </strong>
          <p>{u.email}</p>
          <small>
            {u.filiere} {u.groupe}
          </small>
        </div>
      ))}
      {!matches.length && <p>Aucun utilisateur trouvé.</p>}
    </Panel>
  )
}

export default function Dashboard({ user, bookingCount, navigate }) {
  const resource = useResource('/api/v1/dashboard')
  if (!resource.data) return <Feedback {...resource} />
  const { courses, exams, announcements, meetings, users } = resource.data
  const stats = users
    ? [
        ['Étudiants', users.filter((u) => u.role === 'ETUDIANT').length],
        ['Professeurs', users.filter((u) => u.role === 'PROFESSEUR').length],
        ['Cours', courses.length],
        ['Examens', exams.length],
      ]
    : [
        ['Cours', courses.length],
        ['Annonces', announcements.length],
        ['Réservations', bookingCount],
      ]
  const today = user.now.slice(0, 10)
  return (
    <>
      <section className="overview">
        <div>
          <h2>Bonjour, {user.name.split(' ')[0]}</h2>
          <p>{[user.program, user.group].filter(Boolean).join(' · ') || 'ENSA Khouribga'}</p>
        </div>
        <dl>
          {stats.map(([label, count]) => (
            <div key={label}>
              <dt>{label}</dt>
              <dd>{count}</dd>
            </div>
          ))}
        </dl>
      </section>
      <div className="dashboard-grid">
        <Panel
          icon={BookOpen}
          title={users ? 'Catalogue des cours' : 'Mes cours'}
          action={
            <button className="text-link" onClick={() => navigate('week')}>
              Planning <ArrowRight />
            </button>
          }
        >
          {courses.map((c) => (
            <div className="listing" key={c.id}>
              <strong>{c.intitule}</strong>
              <span>
                {c.code} · {c.semestre}
              </span>
              <p>
                {c.filiere} · {c.prof || 'Enseignant à préciser'}
              </p>
            </div>
          ))}
          {!courses.length && <p>Aucun cours associé à votre profil.</p>}
        </Panel>
        <Panel icon={Megaphone} title="Annonces">
          {announcements.map((a) => (
            <div className="listing" key={a.id}>
              <strong>{a.titre}</strong>
              <p>{a.contenu}</p>
              <small>
                {a.auteur || 'Administration'} · {dateLabel(a.date)}
                {users && ' · ' + a.cible}
              </small>
            </div>
          ))}
          {!announcements.length && <p>Aucune annonce.</p>}
        </Panel>
        <Panel icon={CalendarDays} title="Examens">
          <Events items={exams} today={today} />
        </Panel>
        {meetings && (
          <Panel icon={CalendarClock} title="Réunions">
            <Events items={meetings} today={today} />
          </Panel>
        )}
        {users && <Accounts users={users} />}
      </div>
    </>
  )
}
