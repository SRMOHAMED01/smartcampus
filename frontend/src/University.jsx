import React, { useState } from 'react'
import { ArrowRight, GraduationCap, BookOpen, CalendarCheck, Users } from 'lucide-react'
import Campus from './Campus'
import faculty from './faculty.json'
import './university.css'

const site = 'http://ensak.usms.ac.ma/ensak/'
const programs = [
  ['GE', 'Génie électrique', 'Automatismes, électronique et systèmes embarqués.'],
  ['GI', 'Génie informatique', 'Conception de logiciels et de systèmes informatiques.'],
  ['GPEE', 'Génie des procédés, énergie et environnement', 'Transformation industrielle et maîtrise des impacts environnementaux.'],
  ['GRT', 'Génie des réseaux et télécommunications', 'Conception et exploitation des réseaux de communication.'],
  ['IID', 'Informatique et ingénierie des données', 'Analyse de données, apprentissage statistique et intelligence artificielle.'],
]
const departments = [...new Set(faculty.map(([, department]) => department))].sort()
const normalize = text => text.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase()

function Directory() {
  const [query, search] = useState('')
  const [department, filter] = useState('')
  const results = faculty.filter(([name, dept]) =>
    (!department || department === dept) && normalize(name).includes(normalize(query.trim())))
  return (
    <section id="professeurs">
      <span className="eyebrow">Annuaire · ENSA Khouribga</span>
      <h2>Nos professeurs</h2>
      <div className="directoryFields">
        <input type="search" aria-label="Nom du professeur" placeholder="Rechercher un professeur"
          value={query} onChange={event => search(event.target.value)} />
        <select aria-label="Département" value={department} onChange={event => filter(event.target.value)}>
          <option value="">Tous les départements</option>
          {departments.map(item => <option key={item}>{item}</option>)}
        </select>
      </div>
      <p aria-live="polite">{results.length} résultat(s) sur {faculty.length}</p>
      <ul tabIndex={0} aria-label="Professeurs et départements">
        {results.map(([name, dept]) => <li key={name}><strong>{name}</strong><span>{dept}</span></li>)}
      </ul>
      <a href={site + 'professeurs-ensak-2/'}>Coordonnées dans l’annuaire officiel <ArrowRight /></a>
    </section>
  )
}

export default function University() {
  return (
    <main className="university wrap">
      <div className="schoolBar">
        <a className="brand" href="/"><GraduationCap /> ENSA Khouribga</a>
        <a href="#formations">Formations</a>
        <a href="#professeurs">Professeurs</a>
        <a href="#contact">Contact</a>
        <a className="primary" href="/campus">Mon espace <ArrowRight /></a>
      </div>
      <div className="welcome">
        <div>
          <span className="eyebrow">Université Sultan Moulay Slimane</span>
          <h1>École Nationale des Sciences Appliquées de Khouribga</h1>
          <a href="#formations">Découvrir le cycle ingénieur ↓</a>
        </div>
        <Campus />
      </div>
      <div className="shortcuts">
        <a href="/emploi-du-temps"><CalendarCheck /> Emploi du temps</a>
        <a href="/notes"><BookOpen /> Notes et absences</a>
        <a href="/salles"><Users /> Salles d’étude</a>
        <a href="http://ensak.usms.ac.ma/app">E-services ENSAK <ArrowRight /></a>
      </div>
      <section id="formations">
        <span className="eyebrow">Formation initiale</span>
        <h2>Cycle ingénieur</h2>
        <div className="programs">
          {programs.map(([code, title, summary]) => (
            <div key={code}><strong>{code}</strong><h3>{title}</h3><p>{summary}</p></div>
          ))}
        </div>
        <a href={site + 'cycle-ingenieur/'}>Programmes et conditions d’admission <ArrowRight /></a>
      </section>
      <Directory />
      <footer id="contact">
        <h2>ENSA Khouribga</h2>
        <p>Boulevard Béni Amir, BP 77, Khouribga, Maroc</p>
        <a href="tel:+212523492335">+212 523 492 335</a>
        <a href="mailto:contact.ensak@usms.ma">contact.ensak@usms.ma</a>
        <a href={site}>Actualités et site officiel <ArrowRight /></a>
        <small>SmartCampus · Projet universitaire de démonstration · Données publiques de l’ENSAK</small>
      </footer>
    </main>
  )
}
