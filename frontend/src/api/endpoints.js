import api from './client'

// One small function per backend endpoint. Pages import these instead of
// writing URLs, so every URL lives in one file.
const data = (p) => p.then((r) => r.data)

export const authApi = {
  register: (body) => data(api.post('/api/auth/register', body)),
  login: (body) => data(api.post('/api/auth/login', body)),
}

export const userApi = {
  me: () => data(api.get('/api/users/me')),
  getProfile: () => data(api.get('/api/users/profile')),
  saveProfile: (body) => data(api.put('/api/users/profile', body)),
  changePassword: (body) => data(api.put('/api/users/change-password', body)),
}

export const fitnessApi = {
  calculations: () => data(api.get('/api/fitness/calculations')),
  targets: () => data(api.get('/api/fitness/targets')),
  updateTargets: (body) => data(api.put('/api/fitness/targets', body)),
}

export const nutritionApi = {
  searchFoods: (query) => data(api.get('/api/foods', { params: { query } })),
  daily: (date) => data(api.get('/api/nutrition/daily', { params: { date } })),
  history: (from, to) => data(api.get('/api/nutrition/history', { params: { from, to } })),
  create: (body) => data(api.post('/api/nutrition/entries', body)),
  update: (id, body) => data(api.put(`/api/nutrition/entries/${id}`, body)),
  remove: (id) => data(api.delete(`/api/nutrition/entries/${id}`)),
}

export const workoutApi = {
  exercises: (params) => data(api.get('/api/exercises', { params })),
  list: (page = 0, size = 10) => data(api.get('/api/workouts', { params: { page, size } })),
  get: (id) => data(api.get(`/api/workouts/${id}`)),
  create: (body) => data(api.post('/api/workouts', body)),
  update: (id, body) => data(api.put(`/api/workouts/${id}`, body)),
  remove: (id) => data(api.delete(`/api/workouts/${id}`)),
  exerciseHistory: (exerciseId) => data(api.get(`/api/workouts/exercises/${exerciseId}/history`)),
  personalRecords: () => data(api.get('/api/workouts/personal-records')),
  stats: (weeks = 8) => data(api.get('/api/workouts/stats', { params: { weeks } })),
}

export const planApi = {
  templates: () => data(api.get('/api/workout-plans/templates')),
  list: () => data(api.get('/api/workout-plans')),
  get: (id) => data(api.get(`/api/workout-plans/${id}`)),
  create: (body) => data(api.post('/api/workout-plans', body)),
  update: (id, body) => data(api.put(`/api/workout-plans/${id}`, body)),
  remove: (id) => data(api.delete(`/api/workout-plans/${id}`)),
  complete: (id, day, date) => data(api.post(`/api/workout-plans/${id}/complete`, null, { params: { day, date } })),
}

export const hydrationApi = {
  daily: (date) => data(api.get('/api/hydration/daily', { params: { date } })),
  history: (from, to) => data(api.get('/api/hydration/history', { params: { from, to } })),
  add: (body) => data(api.post('/api/hydration/entries', body)),
  remove: (id) => data(api.delete(`/api/hydration/entries/${id}`)),
  setGoal: (goalMl) => data(api.put('/api/hydration/goal', { goalMl })),
}

export const progressApi = {
  history: (range) => data(api.get('/api/progress/history', { params: { range } })),
  create: (body) => data(api.post('/api/progress', body)),
  update: (id, body) => data(api.put(`/api/progress/${id}`, body)),
  remove: (id) => data(api.delete(`/api/progress/${id}`)),
}

export const dashboardApi = {
  summary: () => data(api.get('/api/dashboard/summary')),
}

// AI calls can take a while, so they get a longer timeout than the default 30 s.
const AI_TIMEOUT = 60000
export const aiApi = {
  status: () => data(api.get('/api/ai/status')),
  chat: (message, history) => data(api.post('/api/ai/chat', { message, history }, { timeout: AI_TIMEOUT })),
  generatePlan: (body) => data(api.post('/api/ai/workout-plan', body, { timeout: AI_TIMEOUT })),
}
