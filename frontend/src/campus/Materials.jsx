import React, { useState } from 'react'
import { useResource } from '../shared/useResource'
import Feedback from '../shared/Feedback'
import { MutationForm } from '../shared/Dialogs'
import { request } from '../shared/api'

export default function Materials({ teacher }) {
  const resource = useResource('/api/v1/materials')
  const [course, select] = useState(null)
  const [message, notify] = useState('')
  if (!resource.data) return <Feedback {...resource} />
  const courses = new Map(resource.data.map(r => [r.course,r.intitule]))
  return <section>{!courses.size && <p>Aucun cours associé.</p>}
    {message && <p role="status">{message}</p>}
    {[...courses].map(([id,name]) => <article key={id}><h2>{name}</h2>
      {resource.data.filter(r => r.course === id).map(r => r.id ?
        <p key={r.id}><a href={'/api/v1/materials/' + r.id}>{r.filename}</a></p> : <p key="empty">Aucun document.</p>)}
      {teacher && <button onClick={() => select(id)}>Ajouter un document</button>}
    </article>)}
    {course && <MutationForm title="Ajouter un document" close={() => select(null)}
      save={body => request('/api/v1/materials/' + course,{method:'POST',body})}
      onSuccess={value => { notify(value); resource.reload() }}>
      <label>Document · 5 Mio maximum<input type="file" required name="file" /></label>
    </MutationForm>}
  </section>
}
