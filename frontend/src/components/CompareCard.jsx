import { ArrowDownRight, ArrowRight, ArrowUpRight, GitCompareArrows } from 'lucide-react'
import { useCallback, useEffect, useState } from 'react'
import { errorMessage } from '../api/client'
import { progressApi } from '../api/endpoints'
import { addDays, isoDate, num, shortDate } from '../utils/format'
import { Card, CardTitle, ErrorMessage, Field, Input, LoadingSpinner, Select } from './ui'

/** Preset pairs of periods: [earlier, later]. */
function presets() {
  const today = isoDate()
  const d = new Date()
  const weekday = (d.getDay() + 6) % 7 // Monday = 0
  const monday = addDays(today, -weekday)
  const firstOfMonth = isoDate(new Date(d.getFullYear(), d.getMonth(), 1))
  const firstOfLastMonth = isoDate(new Date(d.getFullYear(), d.getMonth() - 1, 1))
  return {
    week: { label: 'This week vs last week', a: { from: addDays(monday, -7), to: addDays(monday, -1) }, b: { from: monday, to: today } },
    month: { label: 'This month vs last month', a: { from: firstOfLastMonth, to: addDays(firstOfMonth, -1) }, b: { from: firstOfMonth, to: today } },
    days30: { label: 'Last 30 days vs the 30 before', a: { from: addDays(today, -59), to: addDays(today, -30) }, b: { from: addDays(today, -29), to: today } },
    custom: { label: 'Choose dates…' },
  }
}

// Each metric has its own colour, like the coloured bars in the design reference.
const METRICS = [
  { key: 'avgCalories', label: 'Calories a day', unit: 'kcal', color: 'bg-energy', text: 'text-energy' },
  { key: 'avgProteinG', label: 'Protein a day', unit: 'g', color: 'bg-brand-400', text: 'text-brand-400' },
  { key: 'avgWaterMl', label: 'Water a day', unit: 'ml', color: 'bg-water', text: 'text-water' },
  { key: 'workoutsPerWeek', label: 'Workouts a week', unit: '', color: 'bg-train', text: 'text-train', digits: 1 },
  { key: 'avgWeightKg', label: 'Average weight', unit: 'kg', color: 'bg-weight', text: 'text-weight', digits: 1 },
  { key: 'daysWithFood', label: 'Days with food logged', unit: '', color: 'bg-fat', text: 'text-fat' },
]

const range = (p) => `${shortDate(p.from)} – ${shortDate(p.to)}`

function Row({ m, a, b }) {
  const va = a[m.key]
  const vb = b[m.key]
  const max = Math.max(Number(va) || 0, Number(vb) || 0) || 1
  const fmt = (v) => (v == null ? '–' : `${num(v, m.digits ?? 0)}${m.unit ? ` ${m.unit}` : ''}`)
  const diff = va != null && vb != null ? Number(vb) - Number(va) : null
  const Arrow = diff == null || Math.abs(diff) < 1e-9 ? ArrowRight : diff > 0 ? ArrowUpRight : ArrowDownRight
  return (
    <li className="grid grid-cols-[1fr_auto] items-center gap-x-4 gap-y-1.5 py-3 sm:grid-cols-[160px_1fr_64px]">
      <p className="text-sm font-medium sm:row-span-2">{m.label}</p>
      {/* No arrow when one side has no data: there is nothing to compare. */}
      <span className={`flex items-center justify-end gap-1 text-xs font-semibold sm:order-last sm:row-span-2 ${diff == null ? 'text-ink-400' : m.text}`}>
        {diff == null ? 'no data' : <><Arrow className="h-3.5 w-3.5" aria-hidden />{`${diff > 0 ? '+' : ''}${num(diff, m.digits ?? 0)}`}</>}
      </span>
      <div className="col-span-2 space-y-1.5 sm:col-span-1">
        {[['Earlier', va, 'bg-ink-600'], ['Later', vb, m.color]].map(([label, v, color]) => (
          <div key={label} className="flex items-center gap-2">
            <span className="w-11 shrink-0 text-[11px] text-ink-400">{label}</span>
            <div className="h-2.5 flex-1 overflow-hidden rounded-full bg-ink-800">
              <div className={`h-full rounded-full ${color}`} style={{ width: `${!Number(v) ? 0 : Math.max(2, (Number(v) / max) * 100)}%` }} />
            </div>
            <span className="w-20 shrink-0 text-right text-xs tabular-nums text-ink-200">{fmt(v)}</span>
          </div>
        ))}
      </div>
    </li>
  )
}

/** Two date ranges side by side, e.g. this month against last month. */
export default function CompareCard() {
  const [preset, setPreset] = useState('week')
  const [custom, setCustom] = useState(() => presets().week)
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  const periods = preset === 'custom' ? custom : presets()[preset]

  const load = useCallback(async (a, b) => {
    setLoading(true)
    setError('')
    try {
      setData(await progressApi.compare(a, b))
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [])

  const key = `${periods.a.from}|${periods.a.to}|${periods.b.from}|${periods.b.to}`
  useEffect(() => {
    const [aFrom, aTo, bFrom, bTo] = key.split('|')
    if (!aFrom || !aTo || !bFrom || !bTo) return
    load({ from: aFrom, to: aTo }, { from: bFrom, to: bTo })
  }, [key, load])

  const setDate = (which, field) => (e) => {
    const v = e.target.value
    setCustom((c) => ({ ...c, [which]: { ...c[which], [field]: v } }))
  }

  return (
    <Card accent="weight">
      <CardTitle icon={GitCompareArrows} tone="weight" title="Compare two periods"
        subtitle="Averages count only the days you logged something" />
      <div className="mb-4 flex flex-wrap items-end gap-3">
        <Field label="Periods" className="w-full sm:w-72">
          <Select value={preset} onChange={(e) => setPreset(e.target.value)}
            options={Object.entries(presets()).map(([value, p]) => ({ value, label: p.label }))} />
        </Field>
        {preset === 'custom' && (
          <div className="grid w-full gap-3 sm:grid-cols-2">
            <div className="grid grid-cols-2 gap-2 rounded-xl border border-ink-700 p-3">
              <p className="col-span-2 text-xs font-medium text-ink-300">Earlier period</p>
              <Field label="From"><Input type="date" max={isoDate()} value={custom.a.from} onChange={setDate('a', 'from')} /></Field>
              <Field label="To"><Input type="date" max={isoDate()} value={custom.a.to} onChange={setDate('a', 'to')} /></Field>
            </div>
            <div className="grid grid-cols-2 gap-2 rounded-xl border border-ink-700 p-3">
              <p className="col-span-2 text-xs font-medium text-ink-300">Later period</p>
              <Field label="From"><Input type="date" max={isoDate()} value={custom.b.from} onChange={setDate('b', 'from')} /></Field>
              <Field label="To"><Input type="date" max={isoDate()} value={custom.b.to} onChange={setDate('b', 'to')} /></Field>
            </div>
          </div>
        )}
      </div>
      <ErrorMessage message={error} />
      {loading && !data ? <LoadingSpinner /> : data && (
        <>
          <div className="mb-1 flex flex-wrap gap-2 text-xs">
            <span className="rounded-full bg-ink-800 px-2.5 py-1 text-ink-300">Earlier: {range(data.a)} · {data.a.days} days</span>
            <span className="rounded-full bg-weight/12 px-2.5 py-1 text-weight">Later: {range(data.b)} · {data.b.days} days</span>
          </div>
          <ul className={`divide-y divide-ink-700 ${loading ? 'opacity-60' : ''}`}>
            {METRICS.map((m) => <Row key={m.key} m={m} a={data.a} b={data.b} />)}
          </ul>
        </>
      )}
    </Card>
  )
}
