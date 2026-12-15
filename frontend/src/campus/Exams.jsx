import React from 'react'
import Feedback from '../shared/Feedback'
import { useResource } from '../shared/useResource'
import { dateLabel } from '../shared/format'

export default function Exams() {
  const resource = useResource('/api/v1/dashboard')
  if (!resource.data) return <Feedback {...resource} />

  const exams = resource.data.exams || []
  return (
    <section className="week">
      <div className="weekbar">
        <h2>Examens</h2>
      </div>
      {!exams.length ? (
        <p>Aucun examen programmé.</p>
      ) : (
        exams.map((exam) => (
          <div className="lesson" key={exam.id}>
            <div>
              <strong>{exam.intitule}</strong>
              <br />
              {exam.code} · {exam.type?.replaceAll('_', ' ')}
            </div>
            <div>
              {dateLabel(exam.date)}
              <br />
              {exam.debut} – {exam.fin}
            </div>
            <strong className="location">{exam.salle}</strong>
          </div>
        ))
      )}
    </section>
  )
}