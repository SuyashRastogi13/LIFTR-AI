import { Droplets, Plus } from 'lucide-react'
import { useState } from 'react'
import { ml } from '../utils/format'
import { Button, Input } from './ui'

/** Ring showing today's water, plus quick-add buttons (150 / 250 / 500 ml) and a custom amount. */
export default function WaterTracker({ totalMl, goalMl, onAdd, adding }) {
  const [custom, setCustom] = useState('')
  const pct = Math.min(100, Math.round((totalMl / goalMl) * 100))
  const r = 70
  const c = 2 * Math.PI * r

  const addCustom = (e) => {
    e.preventDefault()
    const n = Number(custom)
    if (n >= 10 && n <= 2000) {
      onAdd(n)
      setCustom('')
    }
  }

  return (
    <div className="flex flex-col items-center gap-6 sm:flex-row sm:items-center">
      <div className="relative h-44 w-44 shrink-0">
        <svg viewBox="0 0 160 160" className="h-full w-full -rotate-90" aria-hidden>
          <circle cx="80" cy="80" r={r} fill="none" className="stroke-ink-700" strokeWidth="12" />
          <circle cx="80" cy="80" r={r} fill="none" strokeWidth="12" strokeLinecap="round"
            strokeDasharray={c} strokeDashoffset={c - (pct / 100) * c} className="stroke-water transition-all duration-700" />
        </svg>
        <div className="absolute inset-0 flex flex-col items-center justify-center" role="status">
          <Droplets className="mb-1 h-5 w-5 text-water" aria-hidden />
          <span className="font-display text-2xl font-bold">{ml(totalMl)}</span>
          <span className="text-xs text-ink-400">of {ml(goalMl)} · {pct}%</span>
        </div>
      </div>
      <div className="w-full space-y-3">
        <p className="text-sm text-ink-300">{totalMl >= goalMl ? 'Goal reached for today.' : `${ml(goalMl - totalMl)} to go.`}</p>
        <div className="grid grid-cols-3 gap-2">
          {[150, 250, 500].map((n) => (
            <Button key={n} variant="secondary" className="whitespace-nowrap max-sm:gap-1! max-sm:px-2!" onClick={() => onAdd(n)} disabled={adding}><Plus className="h-4 w-4" />{n} ml</Button>
          ))}
        </div>
        <form onSubmit={addCustom} className="flex gap-2">
          <Input type="number" inputMode="numeric" min="10" max="2000" placeholder="Custom ml" value={custom} onChange={(e) => setCustom(e.target.value)} aria-label="Custom amount in ml" />
          <Button type="submit" disabled={adding || !custom}>Add</Button>
        </form>
      </div>
    </div>
  )
}
