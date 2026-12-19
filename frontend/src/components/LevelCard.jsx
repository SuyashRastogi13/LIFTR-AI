import { Flame, Star } from 'lucide-react'
import { Link } from 'react-router-dom'
import { num } from '../utils/format'
import ShareProgressButton from './ShareProgress'
import { useAuth } from '../context/AuthContext'
import { IconTile } from './ui'

/**
 * Level and XP bar. The bar fills with the XP earned inside the current level.
 * `link` adds a "See badges" link (used on the dashboard).
 */
export default function LevelCard({ data, link = false, className = '' }) {
  const { user } = useAuth()
  const pct = data.levelSpan > 0 ? Math.min(100, Math.round((data.levelXp / data.levelSpan) * 100)) : 0
  const toNext = Math.max(0, data.levelSpan - data.levelXp)
  return (
    <section className={`stack stack-brand rounded-2xl border border-ink-700 border-t-4 border-t-brand-400 bg-ink-900 p-4 sm:p-5 ${className}`}>
      <div className="flex flex-wrap items-center gap-x-6 gap-y-4">
        <div className="flex items-center gap-3">
          <div className="icon-3d relative grid h-14 w-14 shrink-0 place-items-center rounded-2xl text-brand-400">
            <Star className="absolute h-11 w-11 opacity-15" aria-hidden />
            <span className="font-display text-xl font-bold">{data.level}</span>
          </div>
          <div>
            <p className="text-xs text-ink-400">Level {data.level}</p>
            <p className="font-display text-lg font-semibold leading-tight">{data.title}</p>
            <p className="text-xs text-ink-400">{num(data.xp)} XP in total</p>
          </div>
        </div>

        <div className="min-w-[200px] flex-1">
          <div className="mb-1.5 flex items-baseline justify-between gap-2 text-xs">
            <span className="text-ink-300"><span className="font-semibold text-ink-100">{num(data.levelXp)}</span> / {num(data.levelSpan)} XP</span>
            <span className="text-ink-400">{num(toNext)} XP to level {data.level + 1}</span>
          </div>
          <div className="h-3 overflow-hidden rounded-full bg-ink-700" role="progressbar" aria-label={`Level ${data.level} progress`}
            aria-valuenow={pct} aria-valuemin={0} aria-valuemax={100}>
            <div className="h-full rounded-full bg-gradient-to-r from-brand-400 to-emerald-300 transition-all duration-700" style={{ width: `${pct}%` }} />
          </div>
        </div>

        <div className="flex items-center gap-3">
          <IconTile icon={Flame} tone="energy" size="md" />
          <div>
            <p className="font-display text-lg font-semibold leading-tight">{data.dayStreak} {data.dayStreak === 1 ? 'day' : 'days'}</p>
            <p className="text-xs text-ink-400">{data.dayStreak === 0 ? 'Log anything to start a streak' : data.loggedToday ? 'streak, today counted' : 'streak, log today to keep it'}</p>
          </div>
        </div>

        <div className="flex items-center gap-3">
          {!user?.guest && <ShareProgressButton />}
          {link && <Link to="/achievements" className="text-sm font-medium text-brand-400 hover:underline">See badges</Link>}
        </div>
      </div>
    </section>
  )
}
