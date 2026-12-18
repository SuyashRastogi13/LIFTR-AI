import { CalendarDays } from 'lucide-react'
import { useEffect, useState } from 'react'
import { nutritionApi } from '../api/endpoints'
import { Card, CardTitle } from './ui'
import { addDays, isoDate, longDate, num } from '../utils/format'

const WEEKS = 26
const MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec']
const DAY_LABELS = ['Mon', '', 'Wed', '', 'Fri', '', 'Sun']

/**
 * Buckets for one day, judged by calories eaten against the daily target.
 * Written out in full so Tailwind can find the class names.
 */
const LEVELS = [
  { key: 'none', label: 'Nothing logged', cell: 'bg-ink-700' },
  { key: 'low', label: 'Under 50%', cell: 'bg-brand-400/25' },
  { key: 'mid', label: '50 to 85%', cell: 'bg-brand-400/55' },
  { key: 'on', label: 'On target', cell: 'bg-brand-400' },
  { key: 'over', label: 'Over 115%', cell: 'bg-energy' },
]

function levelFor(day, target) {
  if (day.entryCount === 0) return 'none'
  if (!target) return 'on' // no target yet: just show that something was logged
  const pct = (Number(day.totals.calories) / target) * 100
  if (pct < 50) return 'low'
  if (pct < 85) return 'mid'
  if (pct <= 115) return 'on'
  return 'over'
}

/**
 * GitHub-style grid of the last 26 weeks. Each square is one day, coloured by
 * how close that day's calories were to the target. Data comes from
 * /api/nutrition/history, so it only shows what the user really logged.
 */
export default function CalorieHeatmap({ targetCalories, className = '' }) {
  const [days, setDays] = useState(null)
  const [failed, setFailed] = useState(false)

  // Start on the Monday WEEKS-1 weeks before this week's Monday, so columns line up as weeks.
  const today = isoDate()
  const weekday = (new Date().getDay() + 6) % 7 // Monday = 0
  const from = addDays(today, -weekday - (WEEKS - 1) * 7)

  useEffect(() => {
    nutritionApi.history(from, today).then(setDays).catch(() => setFailed(true))
  }, [from, today])

  const target = targetCalories ? Number(targetCalories) : 0
  const counts = Object.fromEntries(LEVELS.map((l) => [l.key, 0]))
  const cells = (days ?? []).map((d) => {
    const level = levelFor(d, target)
    counts[level] += 1
    return { ...d, level }
  })
  const columns = Array.from({ length: WEEKS }, (_, w) => cells.slice(w * 7, w * 7 + 7))
  const logged = cells.length - counts.none

  return (
    <Card accent="brand" className={className}>
      <CardTitle icon={CalendarDays} tone="brand" title="Logging calendar"
        subtitle={days ? `Each square is a day, coloured by calories against your target · ${logged} days logged` : 'Each square is a day'} />
      {failed ? <p className="py-8 text-center text-sm text-ink-400">Couldn’t load your history.</p> : !days ? (
        <div className="h-32 animate-pulse rounded-xl bg-ink-800" />
      ) : (
        <>
          <div className="overflow-x-auto pb-1">
            <div className="flex gap-1 sm:min-w-[520px]">
              <div className="mr-1 flex flex-col gap-1 text-[10px] leading-none text-ink-400">
                {DAY_LABELS.map((l, i) => <span key={i} className="flex flex-1 items-center">{l}</span>)}
                <span className="mt-1 h-3" />
              </div>
              {columns.map((col, i) => (
                // Phones show the last 12 weeks; wider screens show all 26.
                <div key={i} className={`${i < WEEKS - 12 ? 'hidden sm:flex' : 'flex'} flex-1 flex-col gap-1`}>
                  {col.map((d) => {
                    const info = LEVELS.find((l) => l.key === d.level)
                    const text = `${longDate(d.date)}: ${d.entryCount === 0 ? 'nothing logged' : `${num(d.totals.calories)} kcal`}`
                    return <span key={d.date} title={text} aria-label={text}
                      className={`aspect-square w-full max-w-6 rounded-[4px] ${info.cell} ${d.date === today ? 'ring-2 ring-ink-100/40 ring-offset-1 ring-offset-ink-900' : ''}`} />
                  })}
                  {/* Month name under the first week that starts in a new month */}
                  <span className="mt-1 h-3 text-[10px] leading-none text-ink-400">
                    {col[0] && (i === 0 || col[0].date.slice(5, 7) !== columns[i - 1][0]?.date.slice(5, 7))
                      ? MONTHS[Number(col[0].date.slice(5, 7)) - 1] : ''}
                  </span>
                </div>
              ))}
            </div>
          </div>
          <ul className="mt-4 flex flex-wrap gap-x-4 gap-y-2 border-t border-ink-700 pt-3 text-xs text-ink-300">
            {LEVELS.filter((l) => target || l.key === 'none' || l.key === 'on').map((l) => (
              <li key={l.key} className="flex items-center gap-1.5">
                <span className={`h-2.5 w-2.5 rounded-full ${l.cell}`} />
                {target || l.key === 'none' ? l.label : 'Logged'} <span className="font-medium text-ink-100">{counts[l.key]}</span>
              </li>
            ))}
          </ul>
        </>
      )}
    </Card>
  )
}
