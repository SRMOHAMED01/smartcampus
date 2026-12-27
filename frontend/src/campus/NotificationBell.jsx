import React, { useEffect, useRef, useState } from 'react'
import { Bell } from 'lucide-react'
import { request } from '../shared/api'
import { useResource } from '../shared/useResource'

export default function NotificationBell() {
  const [open, setOpen] = useState(false)
  const root = useRef(null)
  const unread = useResource('/api/v1/notifications/unread-count', { interval: 30000 })
  const latest = useResource(open ? '/api/v1/notifications?size=10' : null, { interval: 30000 })

  useEffect(() => {
    function close(event) {
      if (!root.current?.contains(event.target)) setOpen(false)
    }
    document.addEventListener('mousedown', close)
    return () => document.removeEventListener('mousedown', close)
  }, [])

  const [failure, setFailure] = useState('')
  const error = failure || latest.error || unread.error

  function refresh() {
    setFailure('')
    unread.reload()
    latest.reload()
  }

  async function mark(item) {
    try {
      const action = item ? item.id + '/read' : 'read-all'
      if (!item?.read) await request('/api/v1/notifications/' + action, { method: 'POST' })
      refresh()
      if (item?.link) location.href = item.link
    } catch (exception) {
      setFailure(exception.message)
    }
  }

  const count = unread.data?.count || 0
  const items = latest.data?.content || []
  return (
    <div className="notification-bell" ref={root}>
      <button className="icon-button" aria-label={`Notifications, ${count} non lues`}
        aria-expanded={open} onClick={() => setOpen((value) => !value)}>
        <Bell />
        {error && <b>!</b>}
        {!error && count > 0 && <b>{count}</b>}
      </button>
      {open && (
        <div className="notification-dropdown">
          <div className="notification-header">
            <strong>Notifications</strong>
            {count > 0 && <button onClick={() => mark()}>Tout marquer comme lu</button>}
          </div>
          {error && <p role="alert">{error} <button onClick={refresh}>Réessayer</button></p>}
          {!error && !latest.data && <p>Chargement…</p>}
          {latest.data && !items.length && <p>Aucune notification.</p>}
          {items.map((item) => (
            <button className={item.read ? 'notification-item' : 'notification-item unread'}
              key={item.id} onClick={() => mark(item)}>
              <strong>{item.title}</strong>
              <span>{item.message}</span>
            </button>
          ))}
        </div>
      )}
    </div>
  )
}
