import React, { useSyncExternalStore } from 'react'
import { createRoot } from 'react-dom/client'
import './styles/base.css'
import Assistant from './shared/Assistant'
import Workspace from './campus/Workspace'
import University from './public/University'
import { routes, isPublicPage } from './routes'

function subscribe(listener) {
  window.addEventListener('popstate', listener)
  window.addEventListener('hashchange', listener)
  return () => {
    window.removeEventListener('popstate', listener)
    window.removeEventListener('hashchange', listener)
  }
}

function navigate(page) {
  if (location.pathname !== routes[page] || location.hash) {
    history.pushState(null, '', routes[page])
    window.dispatchEvent(new Event('popstate'))
  }
  window.scrollTo({ top: 0, behavior: 'instant' })
}

function App() {
  const href = useSyncExternalStore(subscribe, () => location.href)
  const url = new URL(href)
  if (isPublicPage(url)) return <><University /><Assistant /></>
  return <Workspace url={url} navigate={navigate} />
}

createRoot(document.getElementById('root')).render(<App />)
