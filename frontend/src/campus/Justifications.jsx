import React, { useState } from 'react'
import Feedback from '../shared/Feedback'
import { MutationForm } from '../shared/Dialogs'
import { request } from '../shared/api'
import { useResource } from '../shared/useResource'

const path = '/api/v1/absences/justifications'
const labels = { PENDING: 'En attente', APPROVED: 'Accepté', REJECTED: 'Refusé' }

export default function Justifications({ review }) {
  const resource = useResource(path)
  const [decision, setDecision] = useState(null)
  const [message, setMessage] = useState('')
  if (!resource.data) return <Feedback {...resource} />
  return <section><h2>Justificatifs</h2>
    {!resource.data.length && <p>Aucun justificatif.</p>}
    {resource.data.map(row => <article className="lesson" key={row.id}>
      <div>{row.heldOn} · Séance {row.session}{review && ' · Étudiant ' + row.student}
        <p>{row.reason}</p><a href={path + '/' + row.id + '/file'}>{row.fileName}</a></div>
      <strong>{labels[row.status]}</strong>
      {review && row.status === 'PENDING' && <div>
        <button onClick={() => setDecision({ row, accept: true })}>Accepter</button>
        <button onClick={() => setDecision({ row, accept: false })}>Refuser</button>
      </div>}
    </article>)}
    {message && <p role="status">{message}</p>}
    {decision && <MutationForm title={decision.accept ? 'Accepter le justificatif' : 'Refuser le justificatif'}
      close={() => setDecision(null)} onSuccess={value => { setMessage(value); resource.reload() }}
      save={() => request(path + '/' + decision.row.id + '/decision?accept=' + decision.accept, { method: 'POST' })} />}
  </section>
}
