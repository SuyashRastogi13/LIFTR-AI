import axios from 'axios'

// One shared Axios instance. The base URL comes from an env variable so the
// same code talks to localhost in development and to Render in production.
const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080',
  timeout: 20000,
})

export default api
