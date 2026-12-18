import { BarChart3 } from 'lucide-react'
import { Card, CardTitle } from './ui'
import { num } from '../utils/format'

/**
 * Coloured horizontal bars: how the last 7 days averaged against the targets.
 * Averages only count days where something was logged, so an unlogged day
 * doesn't look like a day of eating nothing.
 */
export default function WeekBars({ caloriesDays, waterDays, targets, waterGoalMl, className = '' }) {
  const loggedFood = caloriesDays.filter((d) => d.entryCount > 0)
  const loggedWater = waterDays.filter((d) => d.totalMl > 0)
  const avg = (list, pick) => (list.length ? list.reduce((s, d) => s + pick(d), 0) / list.length : 0)

  const rows = [
    targets && { label: 'Calories', color: 'bg-energy', text: 'text-energy',
      pct: (avg(loggedFood, (d) => Number(d.totals.calories)) / Number(targets.calories)) * 100,
      detail: `${num(avg(loggedFood, (d) => Number(d.totals.calories)))} kcal avg` },
    targets && { label: 'Protein', color: 'bg-brand-400', text: 'text-brand-400',
      pct: (avg(loggedFood, (d) => Number(d.totals.proteinG)) / Number(targets.proteinG)) * 100,
      detail: `${num(avg(loggedFood, (d) => Number(d.totals.proteinG)))} g avg` },
    { label: 'Water', color: 'bg-water', text: 'text-water',
      pct: (avg(loggedWater, (d) => d.totalMl) / waterGoalMl) * 100,
      detail: `${num(avg(loggedWater, (d) => d.totalMl) / 1000, 1)} L avg` },
    { label: 'Days logged', color: 'bg-train', text: 'text-train',
      pct: (loggedFood.length / 7) * 100, detail: `${loggedFood.length} of 7 days` },
  ].filter(Boolean)

  return (
    <Card accent="energy" className={className}>
      <CardTitle icon={BarChart3} tone="energy" title="Last 7 days" subtitle="Average of the days you logged, against your targets" />
      <ul className="space-y-4">
        {rows.map((r) => {
          const shown = Math.round(r.pct || 0)
          return (
            <li key={r.label}>
              <div className="mb-1.5 flex items-baseline justify-between text-sm">
                <span>{r.label} <span className="text-xs text-ink-400">· {r.detail}</span></span>
                <span className={`text-xs font-semibold ${r.text}`}>{shown}%</span>
              </div>
              <div className="h-2.5 overflow-hidden rounded-full bg-ink-700" role="progressbar" aria-label={r.label}
                aria-valuenow={Math.min(100, shown)} aria-valuemin={0} aria-valuemax={100}>
                <div className={`h-full rounded-full ${r.color}`} style={{ width: `${Math.min(100, shown)}%` }} />
              </div>
            </li>
          )
        })}
      </ul>
    </Card>
  )
}
