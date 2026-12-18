// LIFTR browser extension popup. Talks to the same REST API as the website,
// with the same JWT login. Everything from the server is shown with
// textContent, never innerHTML, so food names can't inject HTML.

const DEFAULTS = { server: 'http://localhost:8080', appUrl: 'http://localhost:5173' }
const $ = (id) => document.getElementById(id)

// chrome.storage when running as an extension; localStorage when the page is opened directly (for testing).
const store = {
  async get() {
    if (globalThis.chrome?.storage?.local) return chrome.storage.local.get(['token', 'server', 'appUrl', 'name'])
    return JSON.parse(localStorage.getItem('liftr.ext') || '{}')
  },
  async set(values) {
    if (globalThis.chrome?.storage?.local) return chrome.storage.local.set(values)
    localStorage.setItem('liftr.ext', JSON.stringify({ ...(await this.get()), ...values }))
  },
  async clearToken() {
    if (globalThis.chrome?.storage?.local) return chrome.storage.local.remove(['token', 'name'])
    const { token, name, ...rest } = await this.get() // eslint-disable-line no-unused-vars
    localStorage.setItem('liftr.ext', JSON.stringify(rest))
  },
}

let state = { ...DEFAULTS }

async function api(path, options = {}) {
  const res = await fetch(state.server.replace(/\/$/, '') + path, {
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
  const body = res.status === 204 ? null : await res.json().catch(() => null)
  if (!res.ok) throw new Error(body?.message || `Request failed (${res.status})`)
  return body
}

const fmtMl = (v) => (v >= 1000 ? `${(v / 1000).toFixed(2).replace(/\.?0+$/, '')} L` : `${v} ml`)
const fmtNum = (v) => Math.round(Number(v)).toLocaleString()

function setStatus(text, isError = false) {
  const el = $('status')
  el.textContent = text
  el.style.color = isError ? 'var(--red)' : 'var(--brand)'
  if (text && !isError) setTimeout(() => { if (el.textContent === text) el.textContent = '' }, 2500)
}

function show(view) {
  $('login-view').hidden = view !== 'login'
  $('main-view').hidden = view !== 'main'
  $('logout').hidden = view !== 'main'
}

async function loadToday() {
  const [water, food] = await Promise.all([api('/api/hydration/daily'), api('/api/nutrition/daily')])
  $('water-value').textContent = `${fmtMl(water.totalMl)} of ${fmtMl(water.goalMl)}`
  $('water-pct').textContent = `${water.percent}%`
  $('water-bar').style.width = `${water.percent}%`

  const kcal = Number(food.totals.calories)
  if (food.targets) {
    const target = Number(food.targets.calories)
    const pct = Math.round((kcal / target) * 100)
    $('kcal-value').textContent = `${fmtNum(kcal)} of ${fmtNum(target)} kcal`
    $('kcal-pct').textContent = `${pct}%`
    $('kcal-bar').style.width = `${Math.min(100, pct)}%`
    $('protein-line').textContent = `Protein ${fmtNum(food.totals.proteinG)} of ${fmtNum(food.targets.proteinG)} g`
  } else {
    $('kcal-value').textContent = `${fmtNum(kcal)} kcal`
    $('kcal-pct').textContent = ''
    $('protein-line').textContent = 'Finish your profile on the website to get targets.'
  }
}

async function logout(message) {
  await store.clearToken()
  state.token = null
  show('login')
  if (message) {
    $('login-error').textContent = message
    $('login-error').hidden = false
  }
}

function defaultMeal() {
  const h = new Date().getHours()
  return h < 11 ? 'BREAKFAST' : h < 16 ? 'LUNCH' : h < 19 ? 'SNACK' : 'DINNER'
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
      list.replaceChildren(...foods.slice(0, 6).map((f) => {
        const li = document.createElement('li')
        const btn = document.createElement('button')
        const name = document.createElement('span')
        name.textContent = f.name
        const meta = document.createElement('small')
        meta.textContent = `${fmtNum(f.calories)} kcal · ${f.servingDesc}`
        btn.append(name, meta)
        btn.addEventListener('click', () => logFood(f))
        li.append(btn)
        return li
      }))
      if (foods.length === 0) {
        const li = document.createElement('li')
        li.className = 'muted small'
        li.textContent = 'No match. Add custom foods on the website.'
        list.replaceChildren(li)
      }
    } catch (err) {
      setStatus(err.message, true)
    }
  }, 250)
}

async function logFood(food) {
  try {
    await api('/api/nutrition/entries', {
      method: 'POST',
      body: JSON.stringify({ foodId: food.id, mealType: $('meal-type').value, servings: 1 }),
    })
    $('food-search').value = ''
    $('food-results').replaceChildren()
    setStatus(`Logged ${food.name}`)
    await loadToday()
  } catch (err) {
    setStatus(err.message, true)
  }
}

async function addWater(ml) {
  try {
    await api('/api/hydration/entries', { method: 'POST', body: JSON.stringify({ amountMl: ml }) })
    setStatus(`Added ${fmtMl(ml)}`)
    await loadToday()
  } catch (err) {
    setStatus(err.message, true)
  }
}

async function login(e) {
  e.preventDefault()
  const err = $('login-error')
  err.hidden = true
  const server = $('server').value.trim() || DEFAULTS.server
  const appUrl = $('app-url').value.trim() || DEFAULTS.appUrl
  state = { ...state, server, appUrl, token: null }
  $('login-btn').disabled = true
  try {
    const res = await api('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email: $('email').value.trim(), password: $('password').value }),
    })
    state.token = res.token
    state.name = res.user.fullName
    await store.set({ token: res.token, server, appUrl, name: res.user.fullName })
    $('password').value = ''
    await enterMain()
  } catch (ex) {
    err.textContent = ex.message === 'Failed to fetch'
      ? `Can't reach ${server}. Is the LIFTR backend running?`
      : ex.message
    err.hidden = false
  } finally {
    $('login-btn').disabled = false
  }
}

async function enterMain() {
  show('main')
  $('hello').textContent = `Hi, ${(state.name || '').split(' ')[0] || 'there'}`
  $('open-app').href = state.appUrl.replace(/\/$/, '') + '/dashboard'
  $('meal-type').value = defaultMeal()
  try {
    await loadToday()
  } catch (err) {
    if (err.message !== 'Signed out') setStatus(err.message === 'Failed to fetch' ? `Can't reach ${state.server}.` : err.message, true)
  }
}

async function init() {
  state = { ...DEFAULTS, ...(await store.get()) }
  $('server').value = state.server
  $('app-url').value = state.appUrl
  $('login-form').addEventListener('submit', login)
  $('logout').addEventListener('click', () => logout())
  $('food-search').addEventListener('input', onSearch)
  document.querySelectorAll('[data-ml]').forEach((b) => b.addEventListener('click', () => addWater(Number(b.dataset.ml))))
  if (state.token) await enterMain()
  else show('login')
}

init()
