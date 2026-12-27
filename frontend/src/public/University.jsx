import React, { useEffect, useState } from 'react'
import {
  ArrowDown,
  ArrowUpRight,
  CalendarDays,
  ChevronRight,
  ClipboardList,
  DoorOpen,
  LayoutGrid,
  Mail,
  MapPin,
  Menu,
  Phone,
  UserRound,
  X,
} from 'lucide-react'
import CampusNews, { CampusLife } from './CampusNews'
import Brand from '../shared/Brand'
import { routes } from '../routes'
import { official } from '../shared/format'
import Directory from './Directory'
import './university.css'

const links = {
  accueil: 'Accueil',
  actualites: 'Actualités',
  formations: 'Formations',
  professeurs: 'Professeurs',
  clubs: 'Clubs',
  partenaires: 'Partenaires',
  contact: 'Contact',
}
const shortcuts = [
  [CalendarDays, 'Emploi du temps', routes.week],
  [ClipboardList, 'Notes et absences', routes.grades],
  [DoorOpen, 'Réserver une salle', routes.rooms],
  [LayoutGrid, 'E-services ENSAK', 'http://ensak.usms.ac.ma/app'],
]
const programs = [
  ['Génie électrique', 'Électronique, réseaux électriques et commande des systèmes embarqués.'],
  ['Génie industriel', 'Production, qualité, logistique et optimisation des chaînes industrielles.'],
  ['Cybersécurité', 'Protection des infrastructures, des réseaux et des télécommunications.'],
  ['Génie informatique', 'Ingénierie logicielle et systèmes autonomes. Options cloud et sécurité ou développement web.'],
  ['Management et gouvernance des systèmes d’information', 'Pilotage des projets numériques, stratégie et gouvernance des données.'],
  ['Génie des procédés et énergies renouvelables', 'Transformation de la matière, efficacité énergétique et énergies renouvelables.'],
]

function Header() {
  const [open, setOpen] = useState(false)
  const [current, setCurrent] = useState('accueil')
  useEffect(() => {
    document.title = 'SmartCampus · ENSA Khouribga'
    const update = () => {
      const atEnd = window.innerHeight + window.scrollY >= document.documentElement.scrollHeight - 4
      const active = Object.keys(links).filter(
        (id) => document.getElementById(id).getBoundingClientRect().top <= 140,
      )
      setCurrent(atEnd ? 'contact' : active.at(-1) || 'accueil')
    }
    const anchor = document.getElementById(location.hash.slice(1))
    anchor?.scrollIntoView({ behavior: 'instant' })
    update()
    window.addEventListener('scroll', update, { passive: true })
    return () => window.removeEventListener('scroll', update)
  }, [])
  return (
    <header
      className="site-header"
      onKeyDown={(e) => {
        if (e.key === 'Escape') setOpen(false)
      }}
    >
      <div className="wrap header-inner">
        <Brand />
        <nav id="navigation" aria-label="Navigation principale" className={open ? 'is-open' : ''}>
          {Object.entries(links).map(([id, label]) => (
            <a
              key={id}
              href={'#' + id}
              onClick={() => setOpen(false)}
              aria-current={current === id ? 'location' : undefined}
            >
              {label}
            </a>
          ))}
        </nav>
        <a className="primary" href="/connexion">
          <UserRound /> Mon espace
        </a>
        <button
          className="toggle-menu icon-button"
          aria-label={open ? 'Fermer le menu' : 'Ouvrir le menu'}
          aria-expanded={open}
          aria-controls="navigation"
          onClick={() => setOpen(!open)}
        >
          {open ? <X /> : <Menu />}
        </button>
      </div>
    </header>
  )
}

export default function University() {
  return (
    <div className="university" id="accueil">
      <Header />
      <main>
        <section className="welcome">
          <img className="campus-art" src="/mobilite.jpg" alt="Étudiants dans le jardin de l’ENSA Khouribga" fetchPriority="high" />
          <div className="wrap">
            <span className="kicker">Université Sultan Moulay Slimane</span>
            <h1>
              École Nationale des
              <br />
              Sciences Appliquées
              <br />
              <em>de Khouribga</em>
            </h1>
            <div className="welcome-actions">
              <a href="#formations" className="primary">
                Découvrir les formations <ArrowDown />
              </a>
              <a href={official} className="text-link">
                Site officiel <ArrowUpRight />
              </a>
            </div>
          </div>
        </section>
        <nav className="wrap shortcuts" aria-label="Accès rapides">
          {shortcuts.map(([Icon, title, href]) => (
            <a key={href} href={href}>
              <span className="tile-icon">
                <Icon />
              </span>
              <span>{title}</span>
              {href.startsWith('/') ? <ChevronRight /> : <ArrowUpRight />}
            </a>
          ))}
        </nav>
        <CampusNews />
        <section className="wrap courses" id="formations">
          <div className="section-heading">
            <div>
              <span className="kicker">Nos formations</span>
              <h2>Cycle ingénieur</h2>
            </div>
            <a className="text-link" href={official + 'cycle-ingenieur/'}>
              Programmes et admission <ArrowUpRight />
            </a>
          </div>
          <img className="engineering-art" src="/ingenierie.png" loading="lazy"
            alt="Moteur électrique, robot industriel, microprocesseur, éoliennes et unité de transformation" />
          <div className="tracks">
            {programs.map(([title, description]) => (
              <article key={title}>
                <h3>{title}</h3>
                <p>{description}</p>
              </article>
            ))}
          </div>
        </section>
        <Directory />
        <CampusLife />
      </main>
      <footer id="contact">
        <div className="wrap">
          <div>
            <Brand />
            <p>École Nationale des Sciences Appliquées de Khouribga</p>
          </div>
          <div>
            <h2>Contact</h2>
            <a href="mailto:contact.ensak@usms.ma">
              <Mail />
              contact.ensak@usms.ma
            </a>
            <a href="tel:+212523492335">
              <Phone />
              +212 523 492 335
            </a>
          </div>
          <div>
            <h2>Adresse</h2>
            <p>
              <MapPin />
              Boulevard Béni Amir, BP 77
              <br />
              Khouribga, Maroc
            </p>
          </div>
          <div>
            <h2>Liens utiles</h2>
            <a href="#professeurs">Annuaire</a>
            <a href="#clubs">Vie associative</a>
            <a href={official + 'events/'}>Agenda</a>
            <a href="/connexion">Mon espace</a>
          </div>
          <small>
            SmartCampus · Projet universitaire de démonstration · Données publiques de l’ENSAK
          </small>
        </div>
      </footer>
    </div>
  )
}
