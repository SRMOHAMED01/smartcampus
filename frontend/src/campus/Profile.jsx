import React, { useState } from 'react'
import { initials, roles } from '../shared/format'
import { request } from '../shared/api'
import { MutationForm } from '../shared/Dialogs'

export default function Profile({ user }) {
  const [editing, setEditing] = useState(false)
  return <section className="account-page">
    <article className="desk-card">
      <span className="avatar">{initials(user.name)}</span>
      <h2>{user.name}</h2>
      <p>{roles[user.role]}</p>
      {user.program && <p>{user.program} · {user.group}</p>}
    </article>
    <article className="desk-card">
    <h2>Sécurité du compte</h2>
    <p>Après un changement de mot de passe, reconnectez-vous sur vos appareils.</p>
    <button className="secondary" onClick={() => setEditing(true)}>Changer mon mot de passe</button>
    </article>
    {editing && <MutationForm title="Changer mon mot de passe" close={() => setEditing(false)}
      onSuccess={() => location.replace('/login')} save={values => request('/api/v1/account/password', {
        method: 'PUT', body: Object.fromEntries(values)
      })}>
      <label>Mot de passe actuel<input required name="currentPassword" type="password" autoComplete="current-password" /></label>
      <label>Nouveau mot de passe<input required name="newPassword" type="password" autoComplete="new-password" /></label>
    </MutationForm>}
  </section>
}
