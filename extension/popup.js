// LIFTR AI extension popup: a small version of the website.
// It uses the same REST API and the same JWT login as the website.
// Everything that comes from the server is shown with textContent, never innerHTML,
// so food names or AI replies can't inject HTML.

const LIVE = 'https://liftr-ai.onrender.com'
const DEFAULTS = { server: LIVE }
const $ = (id) => document.getElementById(id)
const isExtension = Boolean(globalThis.chrome?.storage?.local)

// chrome.storage when running as an extension; localStorage when the page is opened directly (for testing).
const store = {
  async get() {
    if (isExtension) return chrome.storage.local.get(['token', 'server', 'name', 'tab', 'conversationId'])
    return JSON.parse(localStorage.getItem('liftr.ext') || '{}')
  },
  async set(values) {
    if (isExtension) return chrome.storage.local.set(values)
    localStorage.setItem('liftr.ext', JSON.stringify({ ...(await this.get()), ...values }))
  },
  async clearSession() {
    if (isExtension) return chrome.storage.local.remove(['token', 'name', 'conversationId'])
    const { token, name, conversationId, ...rest } = await this.get() // eslint-disable-line no-unused-vars
    localStorage.setItem('liftr.ext', JSON.stringify(rest))
  },
}

let state = { ...DEFAULTS }
const base = () => state.server.replace(/\/$/, '')

// The free server sleeps when idle. If a request is slow, say so instead of looking broken.
let pending = 0
let wakeTimer = null
async function api(path, options = {}) {
  pending++
  clearTimeout(wakeTimer)
  wakeTimer = setTimeout(() => { if (pending > 0) $('waking').hidden = false }, 4000)
  try {
    const res = await fetch(base() + path, {
      ...options,
      headers: {
        'Content-Type': 'application/json',
        'X-Timezone': Intl.DateTimeFormat().resolvedOptions().timeZone,
        ...(state.token ? { Authorization: `Bearer ${state.token}` } : {}),
        ...options.headers,
      },
    })
    if (res.status === 401 && state.token) {
      await logout('Your session ended. Please sign in again.')
      throw new Error('Signed out')
    }
    const body = res.status === 204 || res.status === 202 ? null : await res.json().catch(() => null)
    if (!res.ok) throw new Error(body?.message || `Request failed (${res.status})`)
    return body
  } catch (err) {
    if (err instanceof TypeError) throw new Error(`Can't reach ${state.server}. Check your connection and try again.`)
    throw err
  } finally {
    pending--
    if (pending === 0) { clearTimeout(wakeTimer); $('waking').hidden = true }
  }
}

const fmtMl = (v) => (v >= 1000 ? `${(v / 1000).toFixed(2).replace(/\.?0+$/, '')} L` : `${v} ml`)
const fmtNum = (v) => Math.round(Number(v)).toLocaleString()
const pct = (v, max) => (max > 0 ? Math.round((Number(v) / Number(max)) * 100) : 0)
const title = (s) => (s ? s.charAt(0) + s.slice(1).toLowerCase() : '')
const el = (tag, cls, text) => { const e = document.createElement(tag); if (cls) e.className = cls; if (text != null) e.textContent = text; return e }

function setStatus(text, isError = false) {
  const s = $('status')
  s.textContent = text
  s.style.color = isError ? 'var(--red)' : 'var(--brand)'
  if (text && !isError) setTimeout(() => { if (s.textContent === text) s.textContent = '' }, 2500)
}
const fail = (err) => { if (err.message !== 'Signed out') setStatus(err.message, true) }

function show(view) {
  $('login-view').hidden = view !== 'login'
  $('main-view').hidden = view !== 'main'
  $('logout').hidden = view !== 'main'
  $('open-app').hidden = view !== 'main'
}

function setRing(id, value, max) {
  const p = Math.min(100, pct(value, max))
  $(id).style.setProperty('--p', p)
  return max > 0 ? `${Math.min(999, pct(value, max))}%` : '–'
}

// ---------- Tabs ----------
const loaders = {}
async function openTab(name) {
  document.querySelectorAll('.tab').forEach((t) => { t.hidden = t.id !== `tab-${name}` })
  document.querySelectorAll('.tabs button').forEach((b) => b.classList.toggle('active', b.dataset.tab === name))
  setStatus('')
  await store.set({ tab: name })
  try { await loaders[name]?.() } catch (err) { fail(err) }
}

// ---------- Today ----------
loaders.today = async () => {
  const [d, a] = await Promise.all([api('/api/dashboard/summary'), api('/api/achievements')])
  $('today-date').textContent = new Date(d.date + 'T12:00:00').toLocaleDateString(undefined, { weekday: 'long', day: 'numeric', month: 'long' })
  $('hello').textContent = `Hi, ${d.fullName.split(' ')[0]}`
  const t = d.nutrition.targets
  $('ring-kcal-pct').textContent = setRing('ring-kcal', d.nutrition.totals.calories, t ? t.calories : 0)
  $('ring-kcal-val').textContent = `${fmtNum(d.nutrition.totals.calories)} kcal`
  $('ring-protein-pct').textContent = setRing('ring-protein', d.nutrition.totals.proteinG, t ? t.proteinG : 0)
  $('ring-protein-val').textContent = `${fmtNum(d.nutrition.totals.proteinG)} g`
  $('ring-water-pct').textContent = setRing('ring-water', d.hydration.totalMl, d.hydration.goalMl)
  $('ring-water-val').textContent = fmtMl(d.hydration.totalMl)

  $('level-num').textContent = a.level
  $('level-label').textContent = `Level ${a.level} · ${fmtNum(a.xp)} XP`
  $('level-title').textContent = a.title
  $('xp-bar').style.width = `${Math.min(100, pct(a.levelXp, a.levelSpan))}%`
  $('xp-line').textContent = `${fmtNum(a.levelXp)} / ${fmtNum(a.levelSpan)} XP`
  $('xp-next').textContent = `${fmtNum(a.levelSpan - a.levelXp)} XP to level ${a.level + 1}`
  $('streak-days').textContent = a.dayStreak
  $('streak-unit').textContent = a.dayStreak === 1 ? 'day streak' : 'day streak'
  const earned = a.badges.filter((b) => b.earned).length
  $('badges-link').textContent = `${earned} of ${a.badges.length} badges earned · see all`

  $('weight-value').textContent = d.weight.currentKg != null
    ? `${Number(d.weight.currentKg).toFixed(1)} kg${d.weight.changeLast30DaysKg != null ? `  (${Number(d.weight.changeLast30DaysKg) > 0 ? '+' : ''}${Number(d.weight.changeLast30DaysKg).toFixed(1)} in 30 days)` : ''}`
    : 'No weigh-ins yet'
  state.today = d
}

async function saveWeight(e) {
  e.preventDefault()
  const kg = Number($('weight-input').value)
  if (!(kg >= 30 && kg <= 300)) return setStatus('Enter a weight between 30 and 300 kg.', true)
  const date = state.today?.date ?? new Date().toISOString().slice(0, 10)
  try {
    // One entry per day: update today's if there is one, else add it.
    const hist = await api('/api/progress/history?range=WEEK')
    const todays = hist.entries.find((x) => x.entryDate === date)
    if (todays) await api(`/api/progress/${todays.id}`, { method: 'PUT', body: JSON.stringify({ ...todays, weightKg: kg }) })
    else await api('/api/progress', { method: 'POST', body: JSON.stringify({ entryDate: date, weightKg: kg }) })
    $('weight-input').value = ''
    setStatus(`Saved ${kg.toFixed(1)} kg`)
    await loaders.today()
  } catch (err) { fail(err) }
}

// ---------- Food ----------
function defaultMeal() {
  const h = new Date().getHours()
  return h < 11 ? 'BREAKFAST' : h < 16 ? 'LUNCH' : h < 19 ? 'SNACK' : 'DINNER'
}

loaders.food = async () => {
  const food = await api('/api/nutrition/daily')
  const kcal = Number(food.totals.calories)
  if (food.targets) {
    const target = Number(food.targets.calories)
    $('kcal-value').textContent = `${fmtNum(kcal)} of ${fmtNum(target)} kcal`
    $('kcal-pct').textContent = `${pct(kcal, target)}%`
    $('kcal-bar').style.width = `${Math.min(100, pct(kcal, target))}%`
  } else {
    $('kcal-value').textContent = `${fmtNum(kcal)} kcal`
    $('kcal-pct').textContent = ''
    $('kcal-bar').style.width = '0%'
  }
  const tt = food.totals
  $('macro-line').textContent = food.targets
    ? `Protein ${fmtNum(tt.proteinG)} of ${fmtNum(food.targets.proteinG)} g · Carbs ${fmtNum(tt.carbsG)} g · Fat ${fmtNum(tt.fatG)} g`
    : `Protein ${fmtNum(tt.proteinG)} g · Carbs ${fmtNum(tt.carbsG)} g · Fat ${fmtNum(tt.fatG)} g`
  const list = $('food-list')
  if (food.entries.length === 0) return list.replaceChildren(el('li', 'empty', 'Nothing yet. Search above to add a food.'))
  list.replaceChildren(...food.entries.map((f) => {
    const li = el('li')
    li.append(el('span', null, f.foodName), el('small', null, `${title(f.mealType)} · ${fmtNum(f.calories)} kcal`))
    const del = el('button', 'del', '×')
    del.setAttribute('aria-label', `Delete ${f.foodName}`)
    del.addEventListener('click', async () => {
      try { await api(`/api/nutrition/entries/${f.id}`, { method: 'DELETE' }); setStatus(`Removed ${f.foodName}`); await loaders.food() } catch (err) { fail(err) }
    })
    li.append(del)
    return li
  }))
}

let searchTimer = null
function onSearch(e) {
  clearTimeout(searchTimer)
  const q = e.target.value.trim()
  const list = $('food-results')
  if (q.length < 2) { list.replaceChildren(); return }
  searchTimer = setTimeout(async () => {
    try {
      const foods = await api(`/api/foods?query=${encodeURIComponent(q)}`)
      if (foods.length === 0) return list.replaceChildren(el('li', 'muted small', 'No match. Add your own foods on the website.'))
      list.replaceChildren(...foods.slice(0, 8).map((f) => {
        const li = el('li')
        const btn = el('button')
        btn.append(el('span', null, f.name), el('small', null, `${fmtNum(f.calories)} kcal · ${f.servingDesc}`))
        btn.addEventListener('click', () => logFood(f))
        li.append(btn)
        return li
      }))
    } catch (err) { fail(err) }
  }, 250)
}

async function logFood(food) {
  const servings = Number($('servings').value) || 1
  try {
    await api('/api/nutrition/entries', {
      method: 'POST',
      body: JSON.stringify({ foodId: food.id, mealType: $('meal-type').value, servings }),
    })
    $('food-search').value = ''
    $('food-results').replaceChildren()
    $('servings').value = '1'
    setStatus(`Logged ${food.name}`)
    await loaders.food()
  } catch (err) { fail(err) }
}

// ---------- Water ----------
loaders.water = async () => {
  const w = await api('/api/hydration/daily')
  $('ring-water-big').style.setProperty('--p', Math.min(100, w.percent))
  $('water-big-val').textContent = fmtMl(w.totalMl)
  $('water-big-goal').textContent = `of ${fmtMl(w.goalMl)} · ${w.percent}%`
  const list = $('water-list')
  if (w.entries.length === 0) return list.replaceChildren(el('li', 'empty', 'No water yet today.'))
  list.replaceChildren(...[...w.entries].reverse().map((x) => {
    const li = el('li')
    li.append(el('span', null, fmtMl(x.amountMl)), el('small', null, new Date(x.consumedAt).toLocaleTimeString(undefined, { hour: '2-digit', minute: '2-digit' })))
    const del = el('button', 'del', '×')
    del.setAttribute('aria-label', `Delete ${fmtMl(x.amountMl)}`)
    del.addEventListener('click', async () => {
      try { await api(`/api/hydration/entries/${x.id}`, { method: 'DELETE' }); setStatus('Removed'); await loaders.water() } catch (err) { fail(err) }
    })
    li.append(del)
    return li
  }))
}

async function addWater(ml) {
  if (!(ml >= 1 && ml <= 5000)) return setStatus('Enter an amount from 1 to 5000 ml.', true)
  try {
    await api('/api/hydration/entries', { method: 'POST', body: JSON.stringify({ amountMl: ml }) })
    setStatus(`Added ${fmtMl(ml)}`)
    await loaders.water()
  } catch (err) { fail(err) }
}

// ---------- Train ----------
loaders.train = async () => {
  const [d, recent] = await Promise.all([api('/api/dashboard/summary'), api('/api/workouts?page=0&size=5')])
  state.today = d
  $('week-count').textContent = `${d.workouts.thisWeek} ${d.workouts.thisWeek === 1 ? 'workout' : 'workouts'}`
  $('week-streak').textContent = `${d.workouts.streakWeeks} ${d.workouts.streakWeeks === 1 ? 'week' : 'weeks'}`
  const plan = d.todayWorkout
  const doneToday = recent.items.some((w) => w.workoutDate === d.date)
  const list = $('plan-list')
  if (!plan) {
    $('plan-title').textContent = 'Nothing planned today'
    list.replaceChildren()
    $('plan-done').hidden = true
    $('plan-note').textContent = doneToday ? 'You already logged a workout today. Nice!' : 'Set a plan as active on the website to see each day’s workout here.'
    return
  }
  $('plan-title').textContent = `${plan.planName} · ${title(plan.dayOfWeek)}`
  list.replaceChildren(...plan.exercises.map((x) => {
    const li = el('li')
    li.append(el('span', null, x.exerciseName), el('small', null, `${x.sets} × ${x.reps}`))
    return li
  }))
  $('plan-done').hidden = doneToday
  $('plan-done').disabled = false
  $('plan-note').textContent = doneToday ? 'Logged for today. Well done!' : 'Press it after training. It logs the session and earns XP.'
}

async function markDone() {
  const plan = state.today?.todayWorkout
  if (!plan) return
  $('plan-done').disabled = true
  try {
    await api(`/api/workout-plans/${plan.planId}/complete?day=${plan.dayOfWeek}&date=${state.today.date}`, { method: 'POST' })
    setStatus('Workout logged. +50 XP')
    await loaders.train()
  } catch (err) { $('plan-done').disabled = false; fail(err) }
}

// Rest timer: counts down to a fixed end time, so it stays right if the popup is slow.
const timer = { length: 90, endsAt: null, left: 90, tick: null }
const clock = (s) => `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`
function drawTimer(statusText) {
  $('timer-clock').textContent = clock(timer.left)
  $('timer-start').textContent = timer.endsAt ? 'Pause' : timer.left !== timer.length ? 'Resume' : 'Start'
  if (statusText) $('timer-status').textContent = statusText
}
function beep() {
  try {
    const ctx = new AudioContext()
    ;[0, 0.35, 0.7].forEach((at) => {
      const o = ctx.createOscillator(); const g = ctx.createGain()
      o.frequency.value = 880
      g.gain.setValueAtTime(0.25, ctx.currentTime + at)
      g.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + at + 0.25)
      o.connect(g).connect(ctx.destination); o.start(ctx.currentTime + at); o.stop(ctx.currentTime + at + 0.25)
    })
  } catch { /* no audio: the screen still says rest is over */ }
}
function startTimer() {
  timer.endsAt = Date.now() + timer.left * 1000
  $('timer-clock').classList.remove('done')
  clearInterval(timer.tick)
  timer.tick = setInterval(() => {
    timer.left = Math.max(0, Math.ceil((timer.endsAt - Date.now()) / 1000))
    if (timer.left === 0) {
      clearInterval(timer.tick); timer.endsAt = null
      $('timer-clock').classList.add('done')
      drawTimer('Rest over. Next set!')
      $('timer-start').textContent = 'Start'
      timer.left = timer.length
      setTimeout(() => { if (!timer.endsAt) { $('timer-clock').classList.remove('done'); drawTimer() } }, 4000)
      beep()
      return
    }
    drawTimer()
  }, 250)
  drawTimer('Resting…')
}
function toggleTimer() {
  if (timer.endsAt) { clearInterval(timer.tick); timer.endsAt = null; drawTimer('Paused') } else startTimer()
}
function pickRest(seconds) {
  document.querySelectorAll('[data-rest]').forEach((c) => c.classList.toggle('active', Number(c.dataset.rest) === seconds))
  clearInterval(timer.tick)
  timer.length = seconds; timer.left = seconds; timer.endsAt = null
  startTimer()
}
function addRest() {
  if (timer.endsAt) timer.endsAt += 15000
  timer.left += 15
  drawTimer()
}
function resetTimer() {
  clearInterval(timer.tick)
  timer.endsAt = null; timer.left = timer.length
  $('timer-clock').classList.remove('done')
  drawTimer('Pick a rest length')
}

// ---------- Coach ----------
function addMsg(kind, text) {
  $('chat-empty').hidden = true
  const m = el('div', `msg ${kind}`, text)
  $('chat').append(m)
  $('chat').scrollTop = $('chat').scrollHeight // scroll only the chat box, not the whole popup
  return m
}

loaders.coach = async () => {
  if (state.coachLoaded) return
  state.coachLoaded = true
  if (!state.conversationId) return
  try {
    const conv = await api(`/api/ai/conversations/${state.conversationId}`)
    ;(conv.messages || []).slice(-8).forEach((m) => addMsg(m.role === 'USER' ? 'me' : 'ai', m.content))
    $('coach-new').hidden = (conv.messages || []).length === 0
  } catch {
    state.conversationId = null
    await store.set({ conversationId: null })
  }
}

async function ask(question) {
  const q = question.trim()
  if (!q) return
  $('coach-input').value = ''
  $('coach-send').disabled = true
  $('coach-starters').hidden = true
  addMsg('me', q)
  const thinking = addMsg('note', 'The coach is thinking…')
  try {
    const res = await api('/api/ai/chat', { method: 'POST', body: JSON.stringify({ message: q, conversationId: state.conversationId ?? undefined }) })
    thinking.remove()
    addMsg('ai', res.reply)
    if (res.fallback) addMsg('note', 'The AI was unavailable, so this answer comes from your logs.')
    state.conversationId = res.conversationId ?? state.conversationId
    await store.set({ conversationId: state.conversationId })
    $('coach-new').hidden = false
  } catch (err) {
    thinking.remove()
    fail(err)
  } finally {
    $('coach-send').disabled = false
  }
}

async function newChat() {
  state.conversationId = null
  await store.set({ conversationId: null })
  $('chat').replaceChildren($('chat-empty'))
  $('chat-empty').hidden = false
  $('coach-starters').hidden = false
  $('coach-new').hidden = true
}

// ---------- Sign in / out ----------
async function logout(message) {
  await store.clearSession()
  state = { server: state.server }
  show('login')
  if (message) {
    $('login-error').textContent = message
    $('login-error').hidden = false
  }
}

function originPattern(url) {
  try { return new URL(url).origin + '/*' } catch { return null }
}

async function login(e) {
  e.preventDefault()
  const err = $('login-error')
  err.hidden = true
  const server = ($('server').value.trim() || DEFAULTS.server).replace(/\/$/, '')
  const pattern = originPattern(server)
  if (!pattern) { err.textContent = 'The server address isn’t a valid web address.'; err.hidden = false; return }
  // A server other than the live site needs the user's OK first. Ask right away, while this click still counts.
  if (isExtension && server !== LIVE && chrome.permissions?.request) {
    const ok = await chrome.permissions.request({ origins: [pattern] })
    if (!ok) { err.textContent = 'LIFTR needs permission to talk to that server.'; err.hidden = false; return }
  }
  const email = $('email').value.trim()
  if (!email || !$('password').value) { err.textContent = 'Enter your email and password.'; err.hidden = false; return }
  state = { server, token: null }
  $('login-btn').disabled = true
  try {
    const res = await api('/api/auth/login', { method: 'POST', body: JSON.stringify({ email, password: $('password').value }) })
    state.token = res.token
    state.name = res.user.fullName
    await store.set({ token: res.token, server, name: res.user.fullName, conversationId: null })
    $('password').value = ''
    await enterMain('today')
  } catch (ex) {
    err.textContent = ex.message
    err.hidden = false
  } finally {
    $('login-btn').disabled = false
  }
}

function setLinks() {
  const site = base()
  $('forgot-link').href = site + '/forgot-password'
  $('register-link').href = site + '/register'
  $('open-app').href = site + '/dashboard'
  $('badges-link').href = site + '/achievements'
  $('privacy-link').href = site + '/privacy'
}

async function enterMain(tab) {
  show('main')
  setLinks()
  $('meal-type').value = defaultMeal()
  await openTab(tab || 'today')
}

async function init() {
  state = { ...DEFAULTS, ...(await store.get()) }
  $('server').value = state.server === LIVE ? '' : state.server
  setLinks()
  $('server').addEventListener('change', () => { state.server = $('server').value.trim() || LIVE; setLinks() })
  $('login-form').addEventListener('submit', login)
  $('logout').addEventListener('click', () => logout())
  document.querySelectorAll('.tabs button').forEach((b) => b.addEventListener('click', () => openTab(b.dataset.tab)))
  $('weight-form').addEventListener('submit', saveWeight)
  $('food-search').addEventListener('input', onSearch)
  document.querySelectorAll('[data-ml]').forEach((b) => b.addEventListener('click', () => addWater(Number(b.dataset.ml))))
  $('water-form').addEventListener('submit', (e) => { e.preventDefault(); addWater(Number($('water-custom').value)).then(() => { $('water-custom').value = '' }) })
  $('plan-done').addEventListener('click', markDone)
  document.querySelectorAll('[data-rest]').forEach((c) => c.addEventListener('click', () => pickRest(Number(c.dataset.rest))))
  $('timer-start').addEventListener('click', toggleTimer)
  $('timer-add').addEventListener('click', addRest)
  $('timer-reset').addEventListener('click', resetTimer)
  $('coach-form').addEventListener('submit', (e) => { e.preventDefault(); ask($('coach-input').value) })
  document.querySelectorAll('[data-q]').forEach((c) => c.addEventListener('click', () => ask(c.dataset.q)))
  $('coach-new').addEventListener('click', newChat)
  if (state.token) await enterMain(state.tab)
  else show('login')
}

init()
