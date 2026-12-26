import React, { useState } from 'react'
import { request } from '../shared/api'
import { FormModal, ConfirmDialog } from '../shared/Dialogs'

export default function CsvImport({ kind, refresh }) {
  const [open, show] = useState(false)
  const [file, select] = useState(null)
  const [preview, result] = useState(null)
  const [confirm, ask] = useState(false)
  const [busy, saving] = useState(false)
  const [error, fail] = useState('')
  const [notice, notify] = useState('')
  const path = '/api/v1/imports/' + kind
  async function submit(commit) {
    ask(false); saving(true); fail('')
    const body = new FormData()
    body.append('file', file)
    try {
      const data = await request(path + '?commit=' + commit,{ method: 'POST',body,returnData: true })
      result(data)
      if (commit && data.imported) { show(false); notify(data.imported + ' lignes importées.'); refresh?.() }
    } catch (e) { fail(e.message) } finally { saving(false) }
  }
  return <div className="export-actions"><button onClick={() => { show(true); select(null); result(null); fail('') }}>Importer un CSV</button>
    {notice && <p role="status">{notice}</p>}
    {open && <FormModal title="Import CSV" busy={busy} close={() => show(false)}>
      <a href={path + '/template'}>Télécharger le modèle</a>
      <label>Fichier UTF-8 · 256 Kio maximum<input type="file" accept=".csv,text/csv" disabled={busy}
        onChange={e => { select(e.target.files[0]); result(null); fail('') }} /></label>
      <button disabled={!file || busy} onClick={() => submit(false)}>Prévisualiser</button>
      {error && <p role="alert">{error}</p>}
      {preview && <><div className="csv-preview"><table><tbody>{preview.rows.map((row,i) =>
        <tr key={i}>{row.map((cell,j) => <td key={j}>{cell}</td>)}</tr>)}</tbody></table></div>
        {preview.errors.map((e,i) => <p role="alert" key={i}>{e}</p>)}
        <button disabled={busy || !!preview.errors.length} onClick={() => ask(true)}>Importer</button></>}
      {confirm && <ConfirmDialog close={() => ask(false)} accept={() => submit(true)} />}
    </FormModal>}</div>
}
