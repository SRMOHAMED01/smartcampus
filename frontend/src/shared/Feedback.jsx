import React from 'react'
import { RefreshCw } from 'lucide-react'

export default function Feedback({ error, reload }) {
  return error ? (
    <div role="alert" className="feedback">
      {error}
      <button className="secondary" onClick={reload}>
        <RefreshCw /> Réessayer
      </button>
    </div>
  ) : (
    <p className="feedback" role="status">
      Chargement…
    </p>
  )
}
