import React, { useState } from 'react'

export function csvCell(value) {
  let text = String(value ?? '')
  if (/^[\s]*[=+@-]|^[\t\r\n]/.test(text)) text = "'" + text
  return '"' + text.replaceAll('"','""') + '"'
}

export default function Exports({ title, headers, rows }) {
  const [busy, saving] = useState(false)
  const [error, fail] = useState('')
  function csv() {
    const data = '\uFEFF' + [headers,...rows].map(row => row.map(csvCell).join(';')).join('\r\n')
    const link = document.createElement('a')
    const url = URL.createObjectURL(new Blob([data],{type:'text/csv;charset=utf-8'}))
    link.href = url; link.download = title + '.csv'; link.click()
    setTimeout(() => URL.revokeObjectURL(url),1000)
  }
  async function pdf() {
    saving(true); fail('')
    try {
      const [{ jsPDF },{ autoTable }] = await Promise.all([import('jspdf'),import('jspdf-autotable')])
      const doc = new jsPDF({ orientation: 'landscape' })
      doc.text(title,14,16)
      autoTable(doc,{ startY:22,head:[headers],body:rows.map(row => row.map(v => String(v ?? ''))) })
      doc.save(title + '.pdf')
    } catch { fail("L’export PDF a échoué.") } finally { saving(false) }
  }
  return <div className="export-actions"><button disabled={!rows.length} onClick={csv}>Exporter en CSV</button>
    <button disabled={!rows.length || busy} onClick={pdf}>Exporter en PDF</button>{error && <p role="alert">{error}</p>}</div>
}

export function GradeExports({ entries }) {
  return <Exports title="Notes" headers={['Cours','Étudiant','CC','TP','Examen','Finale']}
    rows={entries.map(r => [r.title,r.name,r.grades.cc,r.grades.tp,r.grades.exam,r.grades.result])} />
}
