import api from './client'

// One small function per backend endpoint. Pages import these instead of
// writing URLs, so every URL lives in one file.
const data = (p) => p.then((r) => r.data)

export const authApi = {
  register: (body) => data(api.post('/api/auth/register', body)),
  login: (body) => data(api.post('/api/auth/login', body)),
  forgotPassword: (email) => data(api.post('/api/auth/forgot-password', { email })),
  resetPassword: (token, password) => data(api.post('/api/auth/reset-password', { token, password })),
  guest: () => data(api.post('/api/auth/guest')),
}

export const userApi = {
  me: () => data(api.get('/api/users/me')),
  getProfile: () => data(api.get('/api/users/profile')),
  saveProfile: (body) => data(api.put('/api/users/profile', body)),
  changePassword: (body) => data(api.put('/api/users/change-password', body)),
  setMonthlyExport: (enabled) => data(api.put('/api/users/me/monthly-export', { enabled })),
  deleteAccount: (password) => data(api.delete('/api/users/me', { data: { password } })),
  setEmailUpdates: (enabled) => data(api.put('/api/users/me/email-updates', { enabled })),
  unsubscribe: (u, t) => data(api.post('/api/email/unsubscribe', { u, t })),
  claimGuest: (body) => data(api.post('/api/users/me/claim', body)),
  leaveGuest: () => api.delete('/api/users/me/guest'),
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
  goalSuggestion: () => data(api.get('/api/hydration/goal-suggestion')),
  setCreatine: (takesCreatine) => data(api.put('/api/hydration/creatine', { takesCreatine })),
}

export const progressApi = {
  history: (range) => data(api.get('/api/progress/history', { params: { range } })),
  create: (body) => data(api.post('/api/progress', body)),
  update: (id, body) => data(api.put(`/api/progress/${id}`, body)),
  remove: (id) => data(api.delete(`/api/progress/${id}`)),
  compare: (a, b) => data(api.get('/api/progress/compare', { params: { aFrom: a.from, aTo: a.to, bFrom: b.from, bTo: b.to } })),
}

export const dashboardApi = {
  summary: () => data(api.get('/api/dashboard/summary')),
}

// AI calls can take a while, so they get a longer timeout than the default 30 s.
const AI_TIMEOUT = 60000
export const aiApi = {
  status: () => data(api.get('/api/ai/status')),
  // conversationId continues a saved chat; leave it out to start a new one.
  chat: (message, conversationId) => data(api.post('/api/ai/chat', { message, conversationId }, { timeout: AI_TIMEOUT })),
  conversations: () => data(api.get('/api/ai/conversations')),
  conversation: (id) => data(api.get(`/api/ai/conversations/${id}`)),
  deleteConversation: (id) => data(api.delete(`/api/ai/conversations/${id}`)),
  mealIdeas: (mealType, note) => data(api.post('/api/ai/meal-ideas', { mealType, note }, { timeout: AI_TIMEOUT })),
  generatePlan: (body) => data(api.post('/api/ai/workout-plan', body, { timeout: AI_TIMEOUT })),
}

export const adminApi = {
  stats: () => data(api.get('/api/admin/stats')),
  users: () => data(api.get('/api/admin/users')),
  setRole: (id, role) => data(api.put(`/api/admin/users/${id}/role`, { role })),
  foods: (query) => data(api.get('/api/admin/foods', { params: { query } })),
  createFood: (body) => data(api.post('/api/admin/foods', body)),
  updateFood: (id, body) => data(api.put(`/api/admin/foods/${id}`, body)),
  deleteFood: (id) => data(api.delete(`/api/admin/foods/${id}`)),
  suggestions: () => data(api.get('/api/admin/suggestions')),
  visits: (days = 30) => data(api.get('/api/admin/visits', { params: { days } })),
  deleteSuggestion: (id) => data(api.delete(`/api/admin/suggestions/${id}`)),
}

export const exportApi = {
  /** The user's data as a PDF file (Blob). */
  pdf: () => data(api.get('/api/export/pdf', { responseType: 'blob', timeout: 60000 })),
  /** This month so far (1st to today), the same PDF the month-end email sends. */
  monthPdf: () => data(api.get('/api/export/pdf/month', { responseType: 'blob', timeout: 60000 })),
}

export const achievementsApi = {
  /** XP, level, streaks and badges, all worked out from the user's own logs. */
  summary: () => data(api.get('/api/achievements')),
}

export const suggestionApi = {
  send: (category, message) => data(api.post('/api/suggestions', { category, message })),
  mine: () => data(api.get('/api/suggestions/mine')),
}

export const shareApi = {
  create: (showName) => data(api.post('/api/shares', { showName })),
  mine: () => data(api.get('/api/shares/mine')),
  remove: (id) => api.delete(`/api/shares/${id}`),
  view: (slug) => data(api.get(`/api/public/shares/${encodeURIComponent(slug)}`)),
}
