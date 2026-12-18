import axios from 'axios'

const TOKEN_KEY = 'liftr.token'

export const tokenStore = {
  get: () => localStorage.getItem(TOKEN_KEY),
  set: (token) => localStorage.setItem(TOKEN_KEY, token),
  clear: () => localStorage.removeItem(TOKEN_KEY),
}

// One shared Axios instance. The base URL comes from an env variable so the
// same code talks to localhost in development and to Render in production.
const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080',
  timeout: 30000,
})

// Request interceptor: runs before every request. Adds the JWT and the
// browser's time zone (so the backend knows what "today" means for this user).
api.interceptors.request.use((config) => {
  const token = tokenStore.get()
  if (token) config.headers.Authorization = `Bearer ${token}`
  config.headers['X-Timezone'] = Intl.DateTimeFormat().resolvedOptions().timeZone
  return config
})

// Response interceptor: if the token is expired or invalid, log out everywhere.
let onUnauthorized = () => {}
export const setUnauthorizedHandler = (fn) => { onUnauthorized = fn }

api.interceptors.response.use(
  (res) => res,
  (error) => {
    if (error.response?.status === 401 && tokenStore.get()) {
      tokenStore.clear()
      onUnauthorized()
    }
    return Promise.reject(error)
  },
)

/** Turns an Axios error into a message a person can read. */
export function errorMessage(error, fallback = 'Something went wrong. Please try again.') {
  if (!error?.response) return 'Can’t reach the server. Check your connection and try again.'
  return error.response.data?.message ?? fallback
}

/** Field errors from a 400 validation response, e.g. { age: 'must be between 13 and 100' }. */
export function fieldErrors(error) {
  return error?.response?.data?.fields ?? {}
}

export default api
