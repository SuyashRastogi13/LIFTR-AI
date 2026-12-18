import { ChevronLeft, ChevronRight } from 'lucide-react'
import { addDays, isoDate, longDate } from '../utils/format'

/** "‹ Monday, 15 December ›" with a Today shortcut. Can't go past today. */
export default function DateSwitcher({ date, onChange }) {
  const today = isoDate()
  return (
    <div className="flex items-center gap-2">
      <button className="rounded-lg border border-ink-700 p-2 hover:bg-ink-800" onClick={() => onChange(addDays(date, -1))} aria-label="Previous day">
        <ChevronLeft className="h-4 w-4" />
      </button>
      <span className="min-w-44 text-center text-sm font-medium">{date === today ? 'Today' : longDate(date)}</span>
      <button className="rounded-lg border border-ink-700 p-2 hover:bg-ink-800 disabled:opacity-40" disabled={date >= today}
        onClick={() => onChange(addDays(date, 1))} aria-label="Next day">
        <ChevronRight className="h-4 w-4" />
      </button>
      {date !== today && <button className="text-sm text-brand-400 hover:underline" onClick={() => onChange(today)}>Today</button>}
    </div>
  )
}
