import React, { useState } from 'react'
import { BookOpen, Users, ShieldCheck, KeyRound, Building2, UserRound } from 'lucide-react'
import './profile.css'
import { initials, roles } from '../shared/format'
import { request } from '../shared/api'
import { MutationForm } from '../shared/Dialogs'

export default function Profile({ user }) {
  const [editing, setEditing] = useState(false)
  const details = [
    [Building2, 'Établissement', 'ENSA Khouribga'],
    [UserRound, 'Profil', roles[user.role]],
    [BookOpen, 'Filière', user.program],
    [Users, 'Groupe', user.group],
  ]
  return <section className="profile-layout">
    <article className="identity-card">
      <div className="identity-cover">
        <span className="identity-initials" aria-hidden="true">{initials(user.name)}</span>
        <div><span>ENSA Khouribga</span><h2>{user.name}</h2></div>
      </div>
      <dl>{details.map(([Icon, label, value]) => value && <div key={label}>
        <dt><Icon />{label}</dt><dd>{value}</dd>
      </div>)}</dl>
    </article>
    <article className="profile-security">
      <div className="security-heading"><ShieldCheck /><h2>Sécurité du compte</h2></div>
      <p>Après avoir changé votre mot de passe, vous devrez vous reconnecter sur vos appareils.</p>
      <button className="primary" onClick={() => setEditing(true)}><KeyRound />Changer mon mot de passe</button>
      <div className="profile-help">
        <strong>Une information à corriger ?</strong>
        <p>Contactez l’administration de l’école pour mettre à jour votre dossier.</p>
        <a href="mailto:contact.ensak@usms.ma">contact.ensak@usms.ma</a>
      </div>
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
