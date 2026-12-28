import React, { useEffect, useState } from 'react'
import { ArrowRight, Eye, EyeOff, LockKeyhole, Mail } from 'lucide-react'
import { roles } from '../shared/format'
import Brand from '../shared/Brand'
import { request } from '../shared/api'

export default function Login({ refresh, expired }) {
  const [error, setError] = useState(
    expired ? 'Votre session a expiré. Reconnectez-vous pour continuer.' : '',
  )
  const [role, selectRole] = useState('ETUDIANT')
  const [busy, setBusy] = useState(false)
  const [show, reveal] = useState(false)
  useEffect(() => {
    document.title = 'Connexion · SmartCampus'
  }, [])

  async function login(event) {
    event.preventDefault()
    setError('')
    setBusy(true)
    try {
      const body = new URLSearchParams(new FormData(event.currentTarget))
      await request('/login', { method: 'POST', body })
      if (['/login', '/connexion'].includes(location.pathname.replace(/\/$/, ''))) location.replace('/campus')
      else refresh()
    } catch (error) {
      setError(error.message)
    } finally {
      setBusy(false)
    }
  }
  return (
    <main className="login">
      <section>
        <div className="login-top">
          <Brand />
          <a className="text-link" href="/">← Accueil</a>
        </div>
        <form onSubmit={login}>
          <span className="kicker">SmartCampus</span>
          <h1>Bienvenue<span>.</span></h1>
          <div className="role-picker" role="group" aria-label="Votre espace">
            {Object.entries(roles).map(([key, label]) =>
              <button key={key} type="button" aria-pressed={key === role}
                onClick={() => { selectRole(key); setError('') }}>{label}</button>)}
          </div>
          <input type="hidden" name="role" value={role} />
          <label htmlFor="email">Adresse universitaire</label>
          <div className="input-icon">
            <Mail />
            <input
              id="email"
              name="email"
              type="email"
              autoComplete="username"
              placeholder="prenom.nom@usms.ac.ma"
              required
            />
          </div>
          <label htmlFor="password">Mot de passe</label>
          <div className="input-icon">
            <LockKeyhole />
            <input
              id="password"
              name="password"
              type={show ? 'text' : 'password'}
              autoComplete="current-password"
              placeholder="••••••••"
              required
            />
            <button
              type="button"
              aria-label={(show ? 'Masquer' : 'Afficher') + ' le mot de passe'}
              onClick={() => reveal(!show)}
            >
              {show ? <EyeOff /> : <Eye />}
            </button>
          </div>
          {error && <p role="alert">{error}</p>}
          <button className="primary" disabled={busy}>
            {busy ? 'Connexion…' : 'Se connecter'} <ArrowRight />
          </button>
        </form>
        <small>ENSA Khouribga · Université Sultan Moulay Slimane</small>
      </section>
      <figure className="campus-photo">
        <img src="/jardin.jpg" alt="Campus de l’ENSA Khouribga" />
        <figcaption>École nationale des<br />sciences appliquées
          <small>Khouribga, Maroc</small>
        </figcaption>
      </figure>
    </main>
  )
}
