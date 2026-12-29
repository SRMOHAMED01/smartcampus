import React, { useState } from 'react'

export function csvCell(value) {
  let text = String(value ?? '')
  if (/^[\s]*[=+@-]|^[\t\r\n]/.test(text)) text = "'" + text
  return '"' + text.replaceAll('"','""') + '"'
}

export function downloadCsv(title, headers, rows) {
  const data = '\uFEFF' + [headers, ...rows].map(row => row.map(csvCell).join(';')).join('\r\n')
  const link = document.createElement('a')
  const url = URL.createObjectURL(new Blob([data], { type: 'text/csv;charset=utf-8' }))
  link.href = url
  link.download = title + '.csv'
  link.click()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}

export default function Exports({ title, headers, rows, emptyMessage }) {
  const [busy, saving] = useState(false)
  const [error, fail] = useState('')
  const disabled = !rows.length && !emptyMessage
  function csv() {
    fail('')
    try {
      downloadCsv(title, headers, rows)
    } catch {
      fail("L’export CSV a échoué.")
    }
  }
  async function pdf() {
    saving(true); fail('')
    try {
      const [{ jsPDF },{ autoTable }] = await Promise.all([import('jspdf'),import('jspdf-autotable')])
      const doc = new jsPDF({ orientation: 'landscape' })
      doc.text(title,14,16)
      if (!rows.length) doc.setFontSize(11).text(emptyMessage, 14, 24)
      autoTable(doc,{ startY:rows.length ? 22 : 30,head:[headers],body:rows.map(row => row.map(v => String(v ?? ''))) })
      doc.save(title + '.pdf')
    } catch { fail("L’export PDF a échoué.") } finally { saving(false) }
  }
  return <div className="export-actions"><button disabled={disabled} onClick={csv}>Exporter en CSV</button>
    <button disabled={disabled || busy} onClick={pdf}>Exporter en PDF</button>{error && <p role="alert">{error}</p>}</div>
}

export function GradeExports({ entries }) {
  return <Exports title="Notes" headers={['Cours','Étudiant','CC','TP','Examen','Finale']}
    rows={entries.map(r => [r.title,r.name,r.grades.cc,r.grades.tp,r.grades.exam,r.grades.result])} />
}
