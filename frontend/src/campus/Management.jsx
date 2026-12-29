import CsvImport from './CsvImport'
import React, { useState } from 'react'
import { useResource } from '../shared/useResource'
import Feedback from '../shared/Feedback'
import { MutationForm } from '../shared/Dialogs'
import { request } from '../shared/api'

const resources = {
  users: ['Utilisateurs', 'email role nom prenom filiere groupe'],
  students: ['Étudiants', 'email nom prenom filiere groupe'],
  meetings: ['Réunions', 'teacherId title description participants date start end room'],
  timetable: ['Emploi du temps', 'courseId day start end room type group'],
  exams: ['Examens', 'courseId program group date start end room type'],
  announcements: ['Annonces', 'title content target'],
  courses: ['Cours', 'intitule code filiere semestre teacherId'],
  rooms: ['Salles', 'name location capacity bookable'],
  equipment: ['Équipements', 'name'],
  'academic-years': ['Années universitaires', 'name active'],
  semesters: ['Semestres', 'name academicYearId active'],
  programs: ['Filières', 'name'],
  'student-groups': ['Groupes', 'name programId'],
  settings: ['Paramètres', 'key value'],
  audit: ['Journal d’audit', 'createdAt actorId action entityType entityId details'],
}
const labels = {
  email: 'Adresse universitaire', role: 'Rôle', nom: 'Nom', prenom: 'Prénom', filiere: 'Filière',
  groupe: 'Groupe', teacherId: 'Identifiant du professeur', title: 'Titre', description: 'Description',
  participants: 'Participants', date: 'Date', start: 'Début', end: 'Fin', room: 'Salle', courseId: 'Identifiant du cours',
  day: 'Jour', type: 'Type', group: 'Groupe', program: 'Filière', content: 'Contenu', target: 'Public',
  intitule: 'Intitulé', code: 'Code', semestre: 'Semestre', name: 'Nom', location: 'Emplacement',
  capacity: 'Capacité', bookable: 'Réservable', active: 'Actif', academicYearId: 'Identifiant de l’année',
  programId: 'Identifiant de la filière', key: 'Paramètre', value: 'Valeur', password: 'Mot de passe',
  createdAt: 'Date', actorId: 'Utilisateur', action: 'Action', entityType: 'Rubrique', entityId: 'Identifiant', details: 'Détails',
}
const choices = { role: ['ETUDIANT','PROFESSEUR','ADMINISTRATEUR'], target: ['TOUS','ETUDIANT','PROFESSEUR','ADMINISTRATEUR'],
  day: ['LUNDI','MARDI','MERCREDI','JEUDI','VENDREDI','SAMEDI'] }
const prefix = '/api/v1/admin/'
const pageSize = 12

function Field({ field, value, section }) {
  if (field === 'content') return <label>Contenu<textarea name={field} rows={5} required defaultValue={value} /></label>
  const options = choices[field] || (field === 'type' && (section === 'exams' ? ['PARTIEL','CONTROLE','EXAMEN_FINAL'] : ['COURS','TD','TP']))
  const type = field.endsWith('Id') || field === 'capacity' ? 'number' : ({ password: 'password', date: 'date', start: 'time', end: 'time', email: 'email', active: 'checkbox', bookable: 'checkbox' })[field] || 'text'
  return <label>{labels[field]}{options ? <select name={field} defaultValue={value ?? options[0]}>
    {options.map(option => <option key={option}>{option}</option>)}</select> :
    <input name={field} type={type} defaultValue={type === 'checkbox' ? undefined : value ?? ''}
      defaultChecked={type === 'checkbox' ? value ?? true : undefined} min={type === 'number' ? 1 : undefined}
      required={!['groupe','group','teacherId','participants','description','filiere','active','bookable'].includes(field)} />}</label>
}

export function Inventory({ id, name, close, success }) {
  const types = useResource('/api/v1/equipment')
  const inventory = useResource(prefix + 'rooms/' + id + '/equipment')
  if (!types.data || !inventory.data) return <><Feedback {...(!types.data ? types : inventory)} /><button onClick={close}>Fermer</button></>
  return <MutationForm title={name ? 'Inventaire · ' + name : 'Équipement de la salle'} close={close} onSuccess={success}
    save={values => request(prefix + 'rooms/' + id + '/equipment', { method: 'PUT',
      body: Object.fromEntries([...values].filter(([,n]) => Number(n) > 0).map(([key,n]) => [key,Number(n)])) })}>
    <p>Ces quantités concernent la salle et toutes ses réservations.</p>
    {types.data.map(t => <label key={t.id}>{t.name}<input type="number" min="0" name={String(t.id)} defaultValue={inventory.data[t.id] || 0} /></label>)}
  </MutationForm>
}

function Records({ section }) {
  const [page,setPage] = useState(0)
  const [query,setQuery] = useState('')
  const [filter,setFilter] = useState('')
  const [modal,open] = useState(null)
  const [message,notify] = useState('')
  const users = ['users','students'].includes(section)
  const endpoint = users ? 'users' : section
  const special = users || ['rooms','courses','settings','audit'].includes(section)
  const resource = useResource(prefix + (special ? endpoint : 'catalog/' + section) + (section === 'audit' ? '?page=' + page + '&size=12' : ''))
  if (!resource.data) return <Feedback {...resource} />
  const fields = resources[section][1].split(' ')
  const source = (resource.data.content || resource.data).filter(row => section !== 'students' || row.role === 'ETUDIANT')
  const filterKey = fields.find(f => ['role','type','active','target','programId','filiere','bookable','entityType'].includes(f)) || fields[0]
  const rows = source.filter(row => (!filter || String(row[filterKey]) === filter) &&
    fields.some(key => String(row[key] ?? '').toLocaleLowerCase().includes(query.toLocaleLowerCase())))
  const pages = section === 'audit' ? resource.data.totalPages : Math.ceil(rows.length / pageSize)
  const current = Math.min(page, Math.max(0,pages - 1))
  const visible = section === 'audit' ? rows : rows.slice(current * pageSize,(current + 1) * pageSize)
  const formFields = modal?.action === 'Réinitialiser' ? ['password'] :
    modal?.action === 'Ajouter' && users ? [...fields,'password'] : fields
  async function save(values) {
    const { row,action } = modal
    const url = prefix + endpoint
    if (action === 'Supprimer') return request(prefix + 'catalog/' + section + '/' + row.id,{ method: 'DELETE' })
    if (['Désactiver','Réactiver'].includes(action)) return request(url + '/' + row.id + (row.active ? '/deactivate' : '/reactivate'), { method: 'POST' })
    if (action === 'Réinitialiser') return request(url + '/' + row.id + '/password/reset', { method: 'POST', body: Object.fromEntries(values) })
    const body = Object.fromEntries(values)
    for (const key of fields) {
      if (key.endsWith('Id') || key === 'capacity') body[key] = body[key] ? Number(body[key]) : null
      if (['active','bookable'].includes(key)) body[key] = values.has(key)
    }
    if (section === 'students') body.role = 'ETUDIANT'
    if (section === 'rooms') body.equipment = row.equipment || ''
    if (section === 'settings') return request(url,{ method: 'PUT', body: { key: row.key,value: body.value } })
    if (action === 'Ajouter') return request(url,{ method: 'POST',body })
    return request((special ? url : prefix + 'catalog/' + section) + '/' + row.id,{ method: 'PUT',body })
  }
  const done = value => { notify(value || 'Enregistré.'); resource.reload() }
  return <section>
    <div className="admin-tools"><input type="search" aria-label="Rechercher" placeholder="Rechercher" value={query} onChange={e => { setQuery(e.target.value); setPage(0) }} />
      <select value={filter} aria-label={labels[filterKey]} onChange={e => { setFilter(e.target.value); setPage(0) }}>
        <option value="">Tous · {labels[filterKey]}</option>
        {[...new Set(source.map(r => String(r[filterKey] ?? '')).filter(Boolean))].map(v => <option key={v}>{v}</option>)}
      </select>
      {!['settings','audit'].includes(section) && <button className="primary" onClick={() => open({ action: 'Ajouter',row: {} })}>{section === 'announcements' ? 'Nouvelle annonce' : 'Ajouter'}</button>}
    </div>
    {["users","students","timetable","exams","rooms"].includes(section) && <CsvImport kind={section} refresh={resource.reload} />}
    {message && <p role="status">{message}</p>}
    {!visible.length && <p>Aucun résultat.</p>}
    {section === 'announcements' ? visible.map(row =>
      <article key={row.id} className="admin-request">
        <div className="request-top">
          <h3>{row.title}</h3>
          <span className="gear-tag">{{TOUS:'Tout le campus',ETUDIANT:'Étudiants',PROFESSEUR:'Professeurs',ADMINISTRATEUR:'Administration'}[row.target] || row.target}</span>
        </div>
        <p className="notice-body">{row.content}</p>
        <div className="request-actions">
          <small>Annonce n° {row.id}</small>
          <button className="text-link" onClick={() => open({action:'Modifier',row})}>Modifier</button>
          <button className="remove-notice" onClick={() => open({action:'Supprimer',row})}>Supprimer</button>
        </div>
      </article>) : visible.map(row => <article className="lesson record" key={row.id ?? row.key}><div>
      {row.id && <strong>N° {row.id}</strong>}
      {fields.map(f => <div key={f}><strong>{labels[f]}</strong> · {String(row[f] ?? '—')}</div>)}</div>
      {section !== 'audit' && <div>{['Modifier',...(users ? [row.active ? 'Désactiver' : 'Réactiver','Réinitialiser'] : section === 'settings' ? [] : ['Supprimer']),...(section === 'rooms' ? ['Inventaire'] : [])].map(action =>
        <button key={action} onClick={() => open({ action,row })}>{action}</button>)}</div>}
    </article>)}
    {pages > 1 && <div><button disabled={!current} onClick={() => setPage(current-1)}>Précédent</button> {current+1} / {pages} <button disabled={current+1 >= pages} onClick={() => setPage(current+1)}>Suivant</button></div>}
    {modal && (modal.action === 'Inventaire' ? <Inventory id={modal.row.id} close={() => open(null)} success={done} /> :
      <MutationForm title={modal.action + ' · ' + resources[section][0]} save={save} close={() => open(null)} onSuccess={done}>
        {modal.action === 'Supprimer' && <p>Confirmer la suppression de « {modal.row.title || modal.row.name || modal.row.id} » ?</p>}
        {['Ajouter','Modifier','Réinitialiser'].includes(modal.action) && formFields.filter(f => section !== 'settings' || f !== 'key').map(field =>
          <Field key={field} field={field} section={section} value={modal.row[field]} />)}
      </MutationForm>)}
  </section>
}

export default function Management({ initial = 'users' }) {
  const hash = location.hash.slice(1)
  const section = initial === 'students' && Object.hasOwn(resources, hash) ? hash : initial
  function select(value) {
    const path = value === 'announcements' ? '/annonces' : value === 'meetings' ? '/reunions' :
      '/etudiants' + (value === 'students' ? '' : '#' + value)
    history.pushState(null, '', path)
    window.dispatchEvent(new Event('popstate'))
  }
  return <section className="admin-list"><div className="admin-heading"><h2>{section === 'announcements' ? 'Publications' : resources[section][0]}</h2>
    <select aria-label="Rubrique" value={section} onChange={e => select(e.target.value)}>
      {Object.entries(resources).map(([key,[label]]) => <option key={key} value={key}>{label}</option>)}</select></div>
    <Records key={section} section={section} /></section>
}
