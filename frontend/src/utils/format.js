// Small display helpers shared by many pages.

export const num = (v, digits = 0) =>
  v == null || Number.isNaN(Number(v)) ? '–' : Number(v).toLocaleString(undefined, { maximumFractionDigits: digits })

export const kcal = (v) => `${num(v)} kcal`
export const grams = (v) => `${num(v)} g`
export const ml = (v) => (v >= 1000 ? `${num(v / 1000, 2)} L` : `${num(v)} ml`)
export const kg = (v) => `${num(v, 1)} kg`

export const signed = (v, unit, digits = 1) => {
  if (v == null) return '–'
  const n = Number(v)
  return `${n > 0 ? '+' : ''}${num(n, digits)} ${unit}`
}

export const titleCase = (s) =>
  s ? s.toLowerCase().split('_').map((w) => w[0].toUpperCase() + w.slice(1)).join(' ') : ''

/** Local calendar date as YYYY-MM-DD (not UTC, which can be "tomorrow" in India late at night). */
export const isoDate = (d = new Date()) => {
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

export const addDays = (iso, days) => {
  const [y, m, d] = iso.split('-').map(Number)
  return isoDate(new Date(y, m - 1, d + days))
}

export const shortDate = (iso) => {
  const [y, m, d] = iso.split('-').map(Number)
  return new Date(y, m - 1, d).toLocaleDateString(undefined, { day: 'numeric', month: 'short' })
}

export const longDate = (iso) => {
  const [y, m, d] = iso.split('-').map(Number)
  return new Date(y, m - 1, d).toLocaleDateString(undefined, { weekday: 'long', day: 'numeric', month: 'long' })
}

export const time = (instant) =>
  new Date(instant).toLocaleTimeString(undefined, { hour: 'numeric', minute: '2-digit' })

export const weekday = (day) => titleCase(day)
