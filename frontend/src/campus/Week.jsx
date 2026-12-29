import './week.css'
import Exports, { downloadCsv } from './Exports'
import CsvImport from './CsvImport'
import React, { useState } from 'react'
import { Clock3, CalendarDays, ChevronLeft, ChevronRight, MapPin, Search } from 'lucide-react'
import { request } from '../shared/api'
import { useResource } from '../shared/useResource'
import Feedback from '../shared/Feedback'
import { dateLabel } from '../shared/format'
import { groupSessions, weekStart } from '../planning'

function Lesson({ group, role, attendance, saving, mark }) {
  const session = group[0]
  const { date, debut, fin, intitule, type_seance, filiere, groupe, prof, salle, status, started } =
    session
  return (
    <div className="lesson">
      <time dateTime={date + 'T' + debut}><Clock3 />{debut.slice(0,5)} – {fin.slice(0,5)}</time>
      <div>
        <strong>
          {intitule} <span className="type">{type_seance}</span>
        </strong>
        <br />
        {filiere} {groupe} · {prof || 'Enseignant à préciser'}
      </div>
      <strong className="location">
        <MapPin />
        {salle}
      </strong>
      {role === 'ETUDIANT' && (
        <span className="mark" data-mark={status}>
          {status || (started ? 'Appel en attente' : 'À venir')}
        </span>
      )}
      {role === 'PROFESSEUR' && (
        <details open={attendance}>
          <summary>
            Gérer les absences · {group.filter((row) => row.status === 'Absent').length} absence(s)
          </summary>
          {attendance && session.student && <button className="secondary" onClick={() =>
            downloadCsv('Appel-' + session.id + '-' + date, ['session','student','date','status'],
              group.filter(r => r.student).map(r => [r.id, r.student, r.date, r.status || '']))
          }>Feuille d’appel CSV · séance {session.id}</button>}
          {!started && <p>Saisie disponible au début de la séance.</p>}
          {!session.student ? (
            <p>Aucun étudiant inscrit.</p>
          ) : (
            group.map((row) => (
              <label key={row.student}>
                {row.name} · {row.classe} · n° {row.student}
                <select
                  disabled={saving || !started}
                  value={row.status || ''}
                  onChange={(event) => mark(row, event.target.value)}
                >
                  <option disabled value="">
                    Non renseigné
                  </option>
                  <option>Présent</option>
                  <option>Absent</option>
                  <option>Justifié</option>
                </select>
              </label>
            ))
          )}
        </details>
      )}
    </div>
  )
}

export default function Week({ role, now, attendance }) {
  const [offset, setOffset] = useState(0)
  const [query, search] = useState('')
  const [day, changeDay] = useState('')
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const week = useResource('/api/v1/week/' + offset, { refreshKey: now })
  const rows = [...(week.data || [])].sort((a,b) =>
    (a.date + a.debut).localeCompare(b.date + b.debut))
  const sessions = groupSessions(rows, day, query)

  const days = new Map()
  for (const group of sessions) {
    const date = group[0].date
    if (!days.has(date)) days.set(date, [])
    days.get(date).push(group)
  }

  function move(next) {
    setError('')
    setOffset(next)
  }

  async function mark(row, status) {
    setSaving(true)
    setError('')
    try {
      await request('/api/v1/attendance', {
        method: 'POST',
        body: { session: row.id, student: row.student, date: row.date, status },
      })
      week.reload()
    } catch (error) {
      setError(error.message)
    } finally {
      setSaving(false)
    }
  }

  return (
    <section className="week">
      {attendance && role === 'PROFESSEUR' && <div className="attendance-panel">
        <h2>Importer une feuille d’appel</h2>
        <p>Téléchargez la feuille CSV sous la séance choisie. Utilisez les numéros étudiants affichés et complétez la colonne « status » avec Présent, Absent ou Justifié. Retirez les lignes à ne pas modifier.</p>
        <p>Importez le fichier après le début du cours, puis vérifiez l’aperçu avant de confirmer. Les exports ci-dessous servent à la consultation.</p>
        <CsvImport kind="absences" refresh={week.reload} />
      </div>}
      <div className="week-controls">
      <Exports title={attendance ? 'Absences' : 'Emploi du temps'} headers={['Cours','Date','Début','Fin','Salle','Étudiant','Statut']}
        rows={sessions.flat().map(r => [r.intitule,r.date,r.debut,r.fin,r.salle,r.name,r.status])} />
      <div className="weekbar">
        <h2><CalendarDays /> Semaine du {dateLabel(weekStart(now, offset))}</h2>
        <button disabled={saving || offset <= -52} onClick={() => move(offset - 1)}>
          <ChevronLeft /> Précédente
        </button>
        <button disabled={saving} onClick={() => move(0)}>
          Cette semaine
        </button>
        <button disabled={saving || offset >= 52} onClick={() => move(offset + 1)}>
          Suivante <ChevronRight />
        </button>
      </div>
      <div className="week-filter">
        <label className="search">
          <Search />
          <input
            type="search"
            placeholder="Cours, salle ou professeur"
            aria-label="Filtrer les séances"
            value={query}
            onChange={(event) => search(event.target.value)}
          />
        </label>
        <select
          aria-label="Filtrer par jour"
          value={day}
          onChange={(event) => changeDay(event.target.value)}
        >
          <option value="">Tous les jours</option>
          {[...new Set(rows.map((row) => row.jour))].map((d) => (
            <option key={d} value={d}>
              {d.charAt(0) + d.slice(1).toLowerCase()}
            </option>
          ))}
        </select>
      </div>
      </div>
      {!week.data ? (
        <Feedback {...week} />
      ) : !rows.length ? (
        <p>Aucune séance pour ce profil.</p>
      ) : (
        !sessions.length && <p className="feedback">Aucune séance ne correspond à ces filtres.</p>
      )}
      {error && <p role="alert">{error}</p>}
      {[...days].map(([date, groups]) => (
        <section className="schedule-day" key={date} data-today={date === now.slice(0,10)}>
          <h3><time dateTime={date}>{dateLabel(date,{weekday:'long',day:'numeric',month:'long'})}</time>
            {date === now.slice(0,10) && <span>Aujourd’hui</span>}
          </h3>
          {groups.map((group) => (
        <Lesson
          key={group[0].id}
          group={group}
          role={role}
          attendance={attendance}
          saving={saving}
          mark={mark}
        />
          ))}
        </section>
      ))}
    </section>
  )
}
