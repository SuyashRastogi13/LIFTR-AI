import { TrendingUp } from 'lucide-react'

/*
 * Small tilted "preview" cards that float around the landing and login pages,
 * giving them a layered, 3D feel. They are decoration (aria-hidden): sample
 * numbers that show what the app tracks, not anyone's real data.
 */

function Tile({ className = '', children }) {
  return (
    <div className={`absolute w-40 rounded-2xl border border-ink-700 bg-ink-900 p-3 shadow-[0_18px_40px_-12px_rgba(15,23,42,0.25)] ${className}`}>
      {children}
    </div>
  )
}

const BARS = [
  { h: 'h-5', c: 'bg-energy' }, { h: 'h-8', c: 'bg-water' }, { h: 'h-4', c: 'bg-train' },
  { h: 'h-10', c: 'bg-fat' }, { h: 'h-7', c: 'bg-brand-400' },
]

export default function FloatingStats({ variant = 'landing' }) {
  const spots = variant === 'auth'
    ? ['left-[8%] top-[10%] -rotate-6', 'right-[10%] top-[18%] rotate-3', 'left-[14%] top-[44%] rotate-2', 'right-[8%] top-[50%] -rotate-3']
    : ['left-[2%] top-[18%] -rotate-6', 'right-[3%] top-[12%] rotate-3', 'left-[6%] top-[62%] rotate-3', 'right-[5%] top-[58%] -rotate-3']
  return (
    // Landing: only on wide screens (xl), so the tiles never touch the headline.
    <div className={`pointer-events-none absolute inset-0 hidden select-none ${variant === 'auth' ? 'lg:block' : 'xl:block'}`} aria-hidden>
      <Tile className={spots[0]}>
        <p className="text-[11px] font-medium text-ink-400">Workouts this week</p>
        <div className="mt-2 flex h-10 items-end gap-1.5">
          {BARS.map((b, i) => <span key={i} className={`w-5 rounded-t-md ${b.h} ${b.c}`} />)}
        </div>
      </Tile>
      <Tile className={spots[1]}>
        <p className="text-[11px] font-medium text-ink-400">Protein today</p>
        <p className="mt-1 font-display text-2xl font-semibold">82%</p>
        <div className="mt-2 h-1.5 rounded-full bg-ink-700"><div className="h-full w-[82%] rounded-full bg-energy" /></div>
      </Tile>
      <Tile className={spots[2]}>
        <p className="text-[11px] font-medium text-ink-400">Water</p>
        <div className="mt-1 flex items-center gap-3">
        <svg viewBox="0 0 48 48" className="h-12 w-12 shrink-0 -rotate-90">
          <circle cx="24" cy="24" r="19" fill="none" strokeWidth="6" className="stroke-ink-700" />
          <circle cx="24" cy="24" r="19" fill="none" strokeWidth="6" strokeLinecap="round" className="stroke-water"
            strokeDasharray="119.4" strokeDashoffset="33" />
        </svg>
          <div>
            <p className="font-display text-lg font-semibold leading-tight">1.8 L</p>
            <p className="text-[11px] text-ink-400">of 2.5 L</p>
          </div>
        </div>
      </Tile>
      <Tile className={spots[3]}>
        <p className="text-[11px] font-medium text-ink-400">Training streak</p>
        <p className="mt-1 flex items-center gap-1.5 font-display text-2xl font-semibold">3 weeks <TrendingUp className="h-4 w-4 text-brand-400" /></p>
        <p className="text-[11px] text-brand-400">+1 this week</p>
      </Tile>
    </div>
  )
}
