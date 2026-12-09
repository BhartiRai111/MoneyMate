import axios from 'axios'

// The access token lives only in memory (never localStorage). The refresh token is an
// HttpOnly cookie set by the backend, so JavaScript cannot read it.
let accessToken = null
let onAuthFailure = () => {}

export const setAccessToken = (token) => {
  accessToken = token
}
export const setAuthFailureHandler = (handler) => {
  onAuthFailure = handler
}

const baseURL = import.meta.env.VITE_API_BASE_URL || '/api'

const apiClient = axios.create({
  baseURL,
  withCredentials: true, // send the refresh-token cookie
  headers: { 'Content-Type': 'application/json' },
})

// /auth/* endpoints are public, so they never carry the access token.
const isAuthUrl = (url = '') => url.startsWith('/auth/')

apiClient.interceptors.request.use((config) => {
  if (accessToken && !isAuthUrl(config.url)) {
    config.headers.Authorization = `Bearer ${accessToken}`
  }
  return config
})

// Every refresh rotates the cookie, so concurrent callers (React StrictMode, parallel 401s)
// must share ONE in-flight request, otherwise the second call would use an already-used token.
let refreshPromise = null

export function refreshSession() {
  refreshPromise ??= axios
    .post(`${baseURL}/auth/refresh`, null, { withCredentials: true })
    .then((response) => {
      setAccessToken(response.data.accessToken)
      return response.data
    })
    .finally(() => {
      refreshPromise = null
    })
  return refreshPromise
}

// On 401 from a normal endpoint: refresh once, then replay the original request.
apiClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    const original = error.config
    if (error.response?.status === 401 && original && !original._retry && !isAuthUrl(original.url)) {
      original._retry = true
      try {
        await refreshSession()
        return apiClient(original)
      } catch {
        setAccessToken(null)
        onAuthFailure()
      }
    }
    return Promise.reject(error)
  },
)

export default apiClient
