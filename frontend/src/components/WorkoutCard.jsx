import { ChevronDown, Pencil, Trash2 } from 'lucide-react'
import { useState } from 'react'
import { workoutApi } from '../api/endpoints'
import { longDate, num } from '../utils/format'

/** A workout in the history list. Expands to show its exercises (loaded on demand). */
export default function WorkoutCard({ summary, onEdit, onDelete }) {
  const [open, setOpen] = useState(false)
  const [detail, setDetail] = useState(null)

  const toggle = async () => {
    const next = !open
    setOpen(next)
    if (next && !detail) setDetail(await workoutApi.get(summary.id))
  }

  return (
    <div className="rounded-2xl border border-ink-700 bg-ink-900">
      <div className="flex items-center gap-3 p-4">
        <button onClick={toggle} className="flex min-w-0 flex-1 items-center gap-3 text-left" aria-expanded={open}>
          <ChevronDown className={`h-4 w-4 shrink-0 text-ink-400 transition-transform ${open ? 'rotate-180' : ''}`} />
          <div className="min-w-0">
            <p className="truncate font-medium">{summary.name}</p>
            <p className="text-xs text-ink-400">
              {longDate(summary.workoutDate)} · {summary.exerciseCount} exercise{summary.exerciseCount === 1 ? '' : 's'}
              {summary.durationMin ? ` · ${summary.durationMin} min` : ''}
              {Number(summary.totalVolumeKg) > 0 ? ` · ${num(summary.totalVolumeKg)} kg volume` : ''}
            </p>
          </div>
        </button>
        <button onClick={async () => onEdit(detail ?? await workoutApi.get(summary.id))} className="rounded-lg p-1.5 text-ink-300 hover:bg-ink-700" aria-label={`Edit ${summary.name}`}><Pencil className="h-4 w-4" /></button>
        <button onClick={() => onDelete(summary)} className="rounded-lg p-1.5 text-ink-300 hover:bg-red-500/15 hover:text-red-300" aria-label={`Delete ${summary.name}`}><Trash2 className="h-4 w-4" /></button>
      </div>
      {open && (
        <div className="border-t border-ink-700 px-4 py-3">
          {!detail ? <p className="text-sm text-ink-400">Loading…</p> : (
            <ul className="space-y-1.5 text-sm">
              {detail.exercises.map((e) => (
                <li key={e.id} className="flex justify-between gap-3">
                  <span>{e.exerciseName}</span>
                  <span className="text-ink-300">{e.sets} × {e.reps}{e.weightKg != null ? ` @ ${num(e.weightKg, 1)} kg` : ''}</span>
                </li>
              ))}
              {detail.notes && <li className="pt-2 text-ink-400">{detail.notes}</li>}
            </ul>
          )}
        </div>
      )}
    </div>
  )
}
