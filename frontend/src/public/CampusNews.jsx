import React from 'react'
import { ArrowUpRight } from 'lucide-react'
import { official } from '../shared/format'

const notices = [
  ['24 déc.', 'ELOGHA SUP · Déposer une réclamation', 'avis-aux-etudiants-les-reclamations-elogha-sup-2/'],
  ['21 déc.', 'Carte MINHATY · Avis aux bénéficiaires', 'avis-aux-etudiants-carte-minhaty-2/'],
  ['15 déc.', 'Concours en gestion financière et comptable · Résultat final',
    'resultat-final-du-concours-de-recrutement-dun-administrateur-de-2%e1%b5%89-grade-en-gestion-financiere-et-comptable-session-du-22-novembre-2026/'],
  ['02 déc.', 'Se connecter à la plateforme ELOGHA SUP', 'avis-aux-etudiants-procedure-de-connexion-a-la-plateforme-elogha-sup-2/'],
]

const clubs = [
  ['jlm', 'Jeunes Leaders Marocains', 'jeunes-leaders-marocains'],
  ['enactus', 'Enactus', 'enactus'],
  ['theatre', 'Théâtre et cinéma', 'theatre-et-cinema'],
  ['masjid', 'Comité Masjid', 'comite-masjid'],
]
const partners = [
  ['usms', 'Université Sultan Moulay Slimane', 'www.usms.ac.ma'],
  ['men', 'Ministère de l’Enseignement supérieur', 'www.enssup.gov.ma'],
  ['cnrst', 'CNRST', 'www.cnrst.ma'],
  ['ocp', 'Groupe OCP', 'www.ocpgroup.ma'],
  ['auf', 'Agence universitaire de la Francophonie', 'www.auf.org'],
]

export default function CampusNews() {
  return <>
    <section id="actualites" className="wrap bulletin">
      <div>
        <span className="kicker">Décembre 2026</span>
        <h2>Actualités</h2>
        {notices.map(([date, title, slug]) =>
          <a className="notice-link" key={slug} href={official + slug}>
            <span>{date}</span>{title}<ArrowUpRight />
          </a>)}
        <a className="text-link" href={official + 'category/news/'}>Tous les avis de l’école <ArrowUpRight /></a>
      </div>
      <aside>
        <span className="kicker">Événements</span>
        <h2>Sur le campus</h2>
        <a href={official + 'events/conference-internationale-sur-les-technologies-convergentes-icct-2026/'}>
          <img src="/jardin.jpg" loading="lazy" alt="Vie étudiante à Khouribga" />
          <small>21 et 22 octobre 2026</small>
          <h3>ICCT 2026 · Les technologies convergentes à Khouribga</h3>
        </a>
        <a className="text-link" href={official + 'events/'}>Agenda de l’école <ArrowUpRight /></a>
      </aside>
    </section>
    <section className="figures">
      <div className="wrap">
        <h2>L’ENSA en chiffres</h2>
        <dl>{[['1 635','Étudiants, dont 37 internationaux'],['66','Enseignants-chercheurs'],
          ['4','Laboratoires'],['22','Agents administratifs et techniques']].map(([n,label]) =>
          <div key={label}><dt>{label}</dt><dd>{n}</dd></div>)}</dl>
      </div>
    </section>
  </>
}

export function CampusLife() {
  return <div className="wrap">
    <section id="clubs">
      <div className="section-heading"><h2>Clubs étudiants</h2>
        <a href={official + 'campus/'} className="text-link">Tous les clubs <ArrowUpRight /></a>
      </div>
      <div className="club-list">{clubs.map(([image, name, slug]) =>
        <a href={official + 'campus/' + slug + '/'} key={slug}>
          <img src={'/' + image + '.jpg'} loading="lazy" alt="" />{name} <ArrowUpRight />
        </a>)}</div>
    </section>
    <section id="partenaires">
      <h2>Partenaires</h2>
      <div className="partner-list">{partners.map(([id,name,domain]) =>
        <a key={id} href={'https://' + domain + '/'}><img src={'/' + id + '.jpg'} alt={name} /></a>)}</div>
    </section>
  </div>
}
