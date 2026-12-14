export const sessionPath = '/api/v1/session'
export const sessionExpired = 'campus:expired'

export async function request(path, { method = 'GET', body, signal } = {}) {
  const form = body instanceof URLSearchParams
  const headers = method === 'GET' ? {} : { 'X-SmartCampus': '1' }
  if (body !== undefined && !form) headers['Content-Type'] = 'application/json'

  let response
  try {
    response = await fetch(path, {
      method,
      headers,
      signal,
      body: form ? body : JSON.stringify(body),
    })
  } catch (error) {
    if (signal?.aborted || error.name === 'AbortError') throw error
    throw new Error('Connexion au campus impossible. Vérifiez votre réseau.')
  }
  signal?.throwIfAborted()
  if (response.status === 204) return
  if (response.status === 401 && path !== '/login') {
    window.dispatchEvent(new Event(sessionExpired))
    // Only the profile request can legitimately have no signed-in user.
    if (path === sessionPath) return null
  }

  const data = await response.json().catch(() => null)
  signal?.throwIfAborted()
  if (!response.ok || data === null) {
    throw new Error(data?.message || 'Service indisponible. Réessayez dans un instant.')
  }
  return data
}
