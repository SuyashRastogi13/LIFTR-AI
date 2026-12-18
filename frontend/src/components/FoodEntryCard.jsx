import { Pencil, Trash2 } from 'lucide-react'
import { num, time } from '../utils/format'

export default function FoodEntryCard({ entry, onEdit, onDelete }) {
  return (
    <div className="flex items-center gap-3 rounded-xl bg-ink-800 px-3 py-2.5">
      <div className="min-w-0 flex-1">
        <p className="truncate text-sm font-medium">{entry.foodName}</p>
        <p className="text-xs text-ink-400">
          {num(entry.servings, 2)} serving{Number(entry.servings) === 1 ? '' : 's'} · {time(entry.consumedAt)} ·
          P {num(entry.proteinG)} g · C {num(entry.carbsG)} g · F {num(entry.fatG)} g
        </p>
      </div>
      <span className="shrink-0 text-sm font-medium">{num(entry.calories)} kcal</span>
      <button onClick={() => onEdit(entry)} className="rounded-lg p-1.5 text-ink-300 hover:bg-ink-700 hover:text-ink-100" aria-label={`Edit ${entry.foodName}`}><Pencil className="h-4 w-4" /></button>
      <button onClick={() => onDelete(entry)} className="rounded-lg p-1.5 text-ink-300 hover:bg-red-500/15 hover:text-red-300" aria-label={`Delete ${entry.foodName}`}><Trash2 className="h-4 w-4" /></button>
    </div>
  )
}
