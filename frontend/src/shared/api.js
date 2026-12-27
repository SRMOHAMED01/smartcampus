import axios from 'axios'

export const sessionPath = '/api/v1/session'
export const bootstrapPath = sessionPath + '/bootstrap'
export const sessionExpired = 'campus:expired'
export const client = axios.create({ timeout: 12000, responseType: 'json', allowAbsoluteUrls: false })
let csrf

async function writeHeaders(signal) {
  if (!csrf) {
    const { data } = await client.get('/api/v1/csrf', { signal })
    if (!data?.token) throw new Error('Session indisponible.')
    csrf = data.token
  }
  return { 'X-CSRF-TOKEN': csrf }
}

export async function request(path, { method = 'GET', body, signal, returnData = false } = {}) {
  try {
    const headers = method === 'GET' ? {} : await writeHeaders(signal)
    const { status, data } = await client.request({ url: path, method, headers, signal, data: body })
    signal?.throwIfAborted()
    if (path === '/login' || path === '/logout') csrf = undefined
    if (status === 204 && path === bootstrapPath) {
      csrf = undefined
      return null
    }
    if (status === 204) return
    if (data == null || typeof data !== 'object') throw new Error('Réponse du serveur invalide.')
    return method === 'GET' || returnData ? data : data.message
  } catch (error) {
    signal?.throwIfAborted()
    if (!axios.isAxiosError(error) || axios.isCancel(error)) throw error
    const status = error.response?.status
    if (status === 401 || status === 403) csrf = undefined
    if (status === 401 && path !== '/login') {
      window.dispatchEvent(new Event(sessionExpired))
      if (path === sessionPath) return null
    }
    if (error.code === 'ECONNABORTED') throw new Error('Délai dépassé. Vérifiez la connexion.')
    throw Object.assign(new Error(error.response?.data?.message || 'Service indisponible. Vérifiez votre connexion.'), { status })
  }
}
