import { Apple, Award, CalendarCheck, Crown, Droplets, Dumbbell, Flame, Lock, Medal, NotebookPen, Scale, Sparkles, Trophy, Zap } from 'lucide-react'
import { useCallback, useEffect, useState } from 'react'
import { errorMessage } from '../api/client'
import { achievementsApi } from '../api/endpoints'
import DashboardCard, { TONES } from '../components/DashboardCard'
import LevelCard from '../components/LevelCard'
import { Card, CardTitle, ErrorMessage, IconTile, LoadingSpinner, PageHeader } from '../components/ui'
import { num } from '../utils/format'

const BADGE_ICONS = {
  'first-workout': Dumbbell, 'workouts-10': Dumbbell, 'workouts-50': Medal,
  'streak-3': Flame, 'streak-7': Flame, 'streak-30': CalendarCheck,
  'pr-1': Trophy, 'pr-10': Trophy, 'protein-7': Apple, 'water-7': Droplets,
  'food-30': NotebookPen, 'weigh-10': Scale, 'level-5': Sparkles, 'level-10': Crown,
}
const LINE_TONES = { workouts: 'train', records: 'weight', food: 'energy', protein: 'brand', water: 'water', weighins: 'weight' }

export default function Achievements() {
  const [data, setData] = useState(null)
  const [error, setError] = useState('')

  const load = useCallback(() => {
    setError('')
    achievementsApi.summary().then(setData).catch((e) => setError(errorMessage(e)))
  }, [])
  useEffect(load, [load])

  if (error) return <ErrorMessage message={error} onRetry={load} />
  if (!data) return <LoadingSpinner />

  const earned = data.badges.filter((b) => b.earned).length

  return (
    <div className="space-y-6">
      <PageHeader icon={Award} tone="brand" title="Achievements" subtitle="Earn XP by logging, level up, and collect badges along the way." />
      <LevelCard data={data} />

      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        <DashboardCard icon={Zap} tone="brand" label="Total XP" value={num(data.xp)} sub={`level ${data.level}, ${data.title}`} />
        <DashboardCard icon={Flame} tone="energy" label="Current streak" value={`${data.dayStreak} d`} sub="days in a row with a log" />
        <DashboardCard icon={CalendarCheck} tone="water" label="Best streak" value={`${data.bestDayStreak} d`} sub="your longest run" />
        <DashboardCard icon={Medal} tone="weight" label="Badges" value={`${earned} / ${data.badges.length}`} sub="earned so far" />
      </div>

      <div className="grid gap-6 lg:grid-cols-[1fr_1.6fr] lg:items-start">
        <Card accent="brand">
          <CardTitle icon={Zap} tone="brand" title="How you earn XP" subtitle="Worked out from your logs, so deleting a log takes its XP back" />
          <ul className="space-y-2">
            {data.breakdown.map((l) => (
              <li key={l.key} className="flex items-center gap-3 rounded-xl bg-ink-800 px-3 py-2.5 text-sm">
                <span className={`h-2.5 w-2.5 shrink-0 rounded-full ${TONES[LINE_TONES[l.key]]?.bar ?? 'bg-brand-400'}`} aria-hidden />
                <span className="flex-1">
                  {l.label}
                  <span className="block text-xs text-ink-400">{l.xpEach} XP each{l.key === 'workouts' ? ', up to 2 a day' : ''}</span>
                </span>
                <span className="text-ink-300">× {num(l.count)}</span>
                <span className="w-16 text-right font-semibold">{num(l.xp)} XP</span>
              </li>
            ))}
          </ul>
        </Card>

        <Card accent="weight">
          <CardTitle icon={Medal} tone="weight" title="Badges" subtitle={`${earned} of ${data.badges.length} earned`} />
          <ul className="grid gap-3 sm:grid-cols-2">
            {data.badges.map((b) => {
              const Icon = BADGE_ICONS[b.key] ?? Award
              const pct = Math.round((b.current / b.target) * 100)
              return (
                <li key={b.key} className={`flex items-center gap-3 rounded-xl border p-3 ${b.earned ? 'border-ink-600 bg-ink-900' : 'border-dashed border-ink-700 bg-ink-800/60'}`}>
                  {b.earned
                    ? <IconTile icon={Icon} tone={b.tone} size="lg" />
                    : <span className="grid h-12 w-12 shrink-0 place-items-center rounded-2xl bg-ink-700/70 text-ink-400"><Lock className="h-5 w-5" aria-hidden /></span>}
                  <div className="min-w-0 flex-1">
                    <p className={`text-sm font-semibold ${b.earned ? '' : 'text-ink-300'}`}>{b.name}</p>
                    <p className="text-xs text-ink-400">{b.description}</p>
                    {!b.earned && (
                      <div className="mt-1.5 flex items-center gap-2">
                        <div className="h-1.5 flex-1 overflow-hidden rounded-full bg-ink-700">
                          <div className={`h-full rounded-full ${TONES[b.tone]?.bar ?? 'bg-brand-400'}`} style={{ width: `${pct}%` }} />
                        </div>
                        <span className="text-[11px] text-ink-400">{num(b.current)}/{num(b.target)}</span>
                      </div>
                    )}
                  </div>
                  {b.earned && <span className="sr-only">Earned</span>}
                </li>
              )
            })}
          </ul>
        </Card>
      </div>
    </div>
  )
}
