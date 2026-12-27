import React, { useState } from 'react'
import { ArrowUpRight, ChevronLeft, ChevronRight, Search } from 'lucide-react'
import contacts from './contacts.json'
import faculty from '../faculty.json'
import { initials, normalize, official } from '../shared/format'

const departments = [...new Set(faculty.map(([, dept]) => dept))].sort((a, b) =>
  a.localeCompare(b, 'fr'),
)
const pageSize = 6

export default function Directory() {
  const [query, search] = useState('')
  const [department, filter] = useState('')
  const [page, setPage] = useState(0)
  const terms = normalize(query.trim()).split(/\s+/)
  const results = faculty.filter(
    ([name, dept]) =>
      (!department || department === dept) && terms.every((term) => normalize(name + ' ' + (contacts[name] || '')).includes(term)),
  )
  const total = Math.ceil(results.length / pageSize)
  return (
    <section id="professeurs" className="directory">
      <div className="wrap">
        <div className="section-heading">
          <div>
            <span className="kicker">Annuaire</span>
            <h2>Nos professeurs</h2>
          </div>
          <a className="text-link" href={official + 'professeurs-ensak-2/'}>
            Annuaire officiel <ArrowUpRight />
          </a>
        </div>
        <div className="directory-fields">
          <label className="search">
            <Search />
            <input
              type="search"
              aria-label="Nom du professeur"
              placeholder="Nom ou adresse institutionnelle"
              value={query}
              onChange={(event) => {
                search(event.target.value)
                setPage(0)
              }}
            />
          </label>
          <select
            aria-label="Département"
            value={department}
            onChange={(event) => {
              filter(event.target.value)
              setPage(0)
            }}
          >
            <option value="">Tous les départements</option>
            {departments.map((item) => (
              <option key={item}>{item}</option>
            ))}
          </select>
        </div>
        <ul className="faculty-list">
          {results.slice(page * pageSize, (page + 1) * pageSize).map(([name, dept]) => (
            <li key={name}>
              <span className="avatar" aria-hidden="true">
                {initials(name)}
              </span>
              <div>
                <strong>{name}</strong>
                <small>{dept}</small>
                {contacts[name] && <a href={'mailto:' + contacts[name]}>{contacts[name]}</a>}
              </div>
            </li>
          ))}
        </ul>
        {!results.length && (
          <button
            className="secondary"
            onClick={() => {
              search('')
              filter('')
              setPage(0)
            }}
          >
            Aucun résultat · Effacer les filtres
          </button>
        )}
        <div className="pager">
          <span aria-live="polite">
            {results.length} professeur{results.length !== 1 ? 's' : ''}
          </span>
          {total > 1 && (
            <>
              <button
                className="icon-button"
                aria-label="Page précédente"
                disabled={!page}
                onClick={() => setPage(page - 1)}
              >
                <ChevronLeft />
              </button>
              <span>
                {page + 1} / {total}
              </span>
              <button
                className="icon-button"
                aria-label="Page suivante"
                disabled={page === total - 1}
                onClick={() => setPage(page + 1)}
              >
                <ChevronRight />
              </button>
            </>
          )}
        </div>
      </div>
    </section>
  )
}
