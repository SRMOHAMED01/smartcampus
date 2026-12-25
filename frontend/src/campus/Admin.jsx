import React from 'react'
import Feedback from '../shared/Feedback'
import { useResource } from '../shared/useResource'
import { dateLabel, roles } from '../shared/format'
import { request } from '../shared/api'

export default function Admin({ section }) {
  const resource = useResource('/api/v1/dashboard')
  const roomBookings = useResource(
    section === 'roomBookings' ? '/api/v1/admin/room-bookings' : null,
  )
  if (!resource.data) return <Feedback {...resource} />
  const data = resource.data

  async function decide(id, action, reason) {
    await request(
      `/api/v1/admin/room-bookings/${id}/${action}`,
      action === 'reject'
        ? { method: 'POST', body: { reason } }
        : { method: 'POST' },
    )
    roomBookings.reload()
  }

  if (section === 'roomBookings') {
    return (
      <section className="week">
        <div className="weekbar"><h2>Demandes de réservation de salles</h2></div>
        {!roomBookings.data ? <Feedback {...roomBookings} /> : (
          roomBookings.data.map((booking) => (
            <div className="lesson" key={booking.id}>
              <div>
                <strong>{booking.room || `Salle ${booking.roomId}`}</strong><br />
                {dateLabel(booking.day)} · {booking.start}:00–{booking.end}:00
              </div>
              <div>{booking.requester || `Utilisateur ${booking.userId}`} · {booking.status}</div>
              {booking.status === 'PENDING' && (
                <div>
                  <button onClick={() => decide(booking.id, 'approve')}>Approuver</button>
                  <button onClick={() => {
                    const reason = window.prompt('Motif du rejet')
                    if (reason) decide(booking.id, 'reject', reason)
                  }}>Rejeter</button>
                </div>
              )}
            </div>
          ))
        )}
      </section>
    )
  }

  if (section === 'students') {
    return (
      <section className="week">
        <div className="weekbar"><h2>Étudiants et utilisateurs</h2></div>
        {(data.users || []).map((user) => (
          <div className="lesson" key={user.id}>
            <div><strong>{user.name}</strong><br />{user.email}</div>
            <div>{roles[user.role]}</div>
            <strong className="location">{[user.filiere, user.groupe].filter(Boolean).join(' · ')}</strong>
          </div>
        ))}
      </section>
    )
  }

  if (section === 'announcements') {
    return (
      <section className="week">
        <div className="weekbar"><h2>Annonces</h2></div>
        {(data.announcements || []).map((item) => (
          <div className="lesson" key={item.id}>
            <div><strong>{item.titre}</strong><br />{item.contenu}</div>
            <div>{item.auteur || 'Administration'}</div>
            <strong className="location">{dateLabel(item.date)} · {item.cible}</strong>
          </div>
        ))}
      </section>
    )
  }

  return (
    <section className="week">
      <div className="weekbar"><h2>Réunions</h2></div>
      {(data.meetings || []).map((meeting) => (
        <div className="lesson" key={meeting.id}>
          <div><strong>{meeting.titre}</strong><br />{meeting.description}</div>
          <div>{dateLabel(meeting.date)} · {meeting.debut} – {meeting.fin}</div>
          <strong className="location">{meeting.salle} · {meeting.participants}</strong>
        </div>
      ))}
    </section>
  )
}