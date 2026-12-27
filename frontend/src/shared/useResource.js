import { useCallback, useEffect, useState } from 'react'
import { request } from './api'

// Keep the current view visible during refresh, but never show data from another path.
export function useResource(path, { interval = 0, refreshKey } = {}) {
  const [state, setState] = useState({})
  const [revision, setRevision] = useState(0)
  const reload = useCallback(() => setRevision((value) => value + 1), [])

  useEffect(() => {
    if (!path) {
      setState({})
      return
    }
    const controller = new AbortController()
    const { signal } = controller
    let timer

    async function load() {
      let retry = true
      try {
        const data = await request(path, { signal })
        if (!signal.aborted) setState({ path, data })
      } catch (error) {
        retry = !(error.status >= 400 && error.status < 500)
        if (!signal.aborted) setState({ path, error: error.message })
      } finally {
        if (!signal.aborted && interval && retry) timer = setTimeout(load, interval)
      }
    }

    load()
    return () => {
      clearTimeout(timer)
      controller.abort()
    }
  }, [path, revision, interval, refreshKey])

  return { ...(state.path === path && state), reload }
}
