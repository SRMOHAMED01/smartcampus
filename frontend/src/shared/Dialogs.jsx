import React, { useEffect, useRef, useState } from 'react'

export function FormModal({ title, close, children, busy }) {
  const dialog = useRef(null)
  useEffect(() => {
    const element = dialog.current
    element.showModal()
    return () => element.close()
  }, [])
  return <dialog className="form-dialog" ref={dialog} aria-label={title} onCancel={event => {
    event.preventDefault()
    if (!busy) close()
  }}>
    <h2>{title}</h2>{children}
    <button className="text-link" type="button" disabled={busy} onClick={close}>Fermer</button>
  </dialog>
}

export function ConfirmDialog({ accept, close }) {
  return <FormModal title="Êtes-vous sûr ?" close={close}>
    <button className="primary" type="button" onClick={accept}>Confirmer</button>
  </FormModal>
}

export function MutationForm({ title, children, save, close, onSuccess }) {
  const [values, setValues] = useState(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  async function submit() {
    setValues(null)
    setBusy(true)
    try {
      const message = await save(values)
      onSuccess(message || 'Modification enregistrée.')
      close()
    } catch (failure) {
      setError(failure.message)
    } finally {
      setBusy(false)
    }
  }
  return <FormModal title={title} close={close} busy={busy}>
    <form onSubmit={event => {
      event.preventDefault()
      setValues(new FormData(event.currentTarget))
    }}>
      <fieldset disabled={busy}>{children}
        <button className="primary">{busy ? 'Enregistrement…' : 'Valider'}</button>
      </fieldset>
      {error && <p role="alert">{error}</p>}
    </form>
    {values && <ConfirmDialog accept={submit} close={() => setValues(null)} />}
  </FormModal>
}
