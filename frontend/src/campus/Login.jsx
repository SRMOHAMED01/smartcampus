import React, { useEffect, useState } from 'react'
import { ArrowLeft, ArrowRight, Eye, EyeOff, LockKeyhole, Mail } from 'lucide-react'
import campus from '../assets/campus.webp'
import Brand from '../shared/Brand'
import { request } from '../shared/api'

export default function Login({ refresh, expired }) {
  const [error, setError] = useState(
    expired ? 'Votre session a expiré. Reconnectez-vous pour continuer.' : '',
  )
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
      refresh()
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
          <a href="/" className="text-link">
            <ArrowLeft /> Accueil
          </a>
        </div>
        <form onSubmit={login}>
          <span className="kicker">Mon espace</span>
          <h1>Bienvenue</h1>
          <p>Connectez-vous avec votre compte universitaire pour accéder à SmartCampus.</p>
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
      <img className="login-art" src={campus} alt="" />
    </main>
  )
}
