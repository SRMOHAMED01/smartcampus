import React, { useState } from 'react'
import { roles } from '../shared/format'
import { request } from '../shared/api'
import { MutationForm } from '../shared/Dialogs'

export default function Profile({ user }) {
  const [editing, setEditing] = useState(false)
  const [message, setMessage] = useState('')
  return <section>
    <h2>{user.name}</h2>
    <p>{[roles[user.role], user.program, user.group].filter(Boolean).join(' · ')}</p>
    <button onClick={() => setEditing(true)}>Changer mon mot de passe</button>
    {message && <p role="status">{message}</p>}
    {editing && <MutationForm title="Changer mon mot de passe" close={() => setEditing(false)}
      onSuccess={() => location.replace('/login')} save={values => request('/api/v1/account/password', {
        method: 'PUT', body: Object.fromEntries(values)
      })}>
      <label>Mot de passe actuel<input required name="currentPassword" type="password" autoComplete="current-password" /></label>
      <label>Nouveau mot de passe<input required name="newPassword" type="password" autoComplete="new-password" /></label>
    </MutationForm>}
  </section>
}
