import { Plus, Trash2 } from 'lucide-react'
import { useState } from 'react'
import { errorMessage } from '../api/client'
import { workoutApi } from '../api/endpoints'
import { isoDate } from '../utils/format'
import ExercisePicker from './ExercisePicker'
import RestTimer from './RestTimer'
import { Button, ErrorMessage, Field, Input, Textarea } from './ui'

const newRow = () => ({ key: crypto.randomUUID(), exerciseId: null, sets: 3, reps: 10, weightKg: '' })

/** Log a new workout or edit one. Each row is one exercise: sets × reps at a weight. */
export default function WorkoutForm({ workout, onSaved }) {
  const [form, setForm] = useState({
    name: workout?.name ?? '',
    workoutDate: workout?.workoutDate ?? isoDate(),
    durationMin: workout?.durationMin ?? '',
    notes: workout?.notes ?? '',
  })
  const [rows, setRows] = useState(workout
    ? workout.exercises.map((e) => ({ key: String(e.id), exerciseId: e.exerciseId, sets: e.sets, reps: e.reps, weightKg: e.weightKg ?? '' }))
    : [newRow()])
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  const setRow = (key, patch) => setRows(rows.map((r) => (r.key === key ? { ...r, ...patch } : r)))

  const submit = async (e) => {
    e.preventDefault()
    setError('')
    if (!form.name.trim()) return setError('Give the workout a name, e.g. “Push day”.')
    if (rows.some((r) => !r.exerciseId)) return setError('Choose an exercise for every row, or remove the empty row.')
    const body = {
      name: form.name,
      workoutDate: form.workoutDate,
      durationMin: form.durationMin === '' ? null : Number(form.durationMin),
      notes: form.notes,
      exercises: rows.map((r) => ({
        exerciseId: r.exerciseId, sets: Number(r.sets), reps: Number(r.reps),
        weightKg: r.weightKg === '' ? null : Number(r.weightKg),
      })),
    }
    setSaving(true)
    try {
      const saved = workout ? await workoutApi.update(workout.id, body) : await workoutApi.create(body)
      onSaved(saved)
    } catch (err) {
      setError(errorMessage(err, 'Check the numbers: sets 1–20, reps 1–100.'))
    } finally {
      setSaving(false)
    }
  }

  return (
    <form onSubmit={submit} className="space-y-4" noValidate>
      <ErrorMessage message={error} />
      <div className="grid gap-3 sm:grid-cols-[2fr_1.2fr_1fr]">
        <Field label="Workout name"><Input value={form.name} onChange={(e) => { const v = e.target.value; setForm((f) => ({ ...f, name: v })) }} placeholder="Push day" /></Field>
        <Field label="Date"><Input type="date" max={isoDate()} value={form.workoutDate} onChange={(e) => { const v = e.target.value; setForm((f) => ({ ...f, workoutDate: v })) }} /></Field>
        <Field label="Minutes"><Input type="number" inputMode="numeric" min="1" value={form.durationMin} onChange={(e) => { const v = e.target.value; setForm((f) => ({ ...f, durationMin: v })) }} /></Field>
      </div>

      <div>
        <div className="mb-2 hidden grid-cols-[1fr_64px_64px_80px_36px] gap-2 px-1 text-xs text-ink-400 sm:grid">
          <span>Exercise</span><span>Sets</span><span>Reps</span><span>kg</span><span />
        </div>
        <div className="space-y-3 sm:space-y-2">
          {rows.map((r) => (
            <div key={r.key} className="grid grid-cols-[1fr_1fr_1fr_36px] gap-2 rounded-xl bg-ink-800/60 p-2 sm:grid-cols-[1fr_64px_64px_80px_36px] sm:bg-transparent sm:p-0">
              <ExercisePicker value={r.exerciseId} onChange={(id) => setRow(r.key, { exerciseId: id })} className="col-span-4 sm:col-span-1" />
              <Input aria-label="Sets" type="number" min="1" max="20" value={r.sets} onChange={(e) => setRow(r.key, { sets: e.target.value })} />
              <Input aria-label="Reps" type="number" min="1" max="100" value={r.reps} onChange={(e) => setRow(r.key, { reps: e.target.value })} />
              <Input aria-label="Weight in kg" type="number" min="0" step="0.5" placeholder="–" value={r.weightKg} onChange={(e) => setRow(r.key, { weightKg: e.target.value })} />
              <button type="button" disabled={rows.length === 1} onClick={() => setRows(rows.filter((x) => x.key !== r.key))}
                className="grid h-10 place-items-center rounded-lg text-ink-400 hover:bg-red-500/15 hover:text-red-300 disabled:opacity-30" aria-label="Remove exercise">
                <Trash2 className="h-4 w-4" />
              </button>
            </div>
          ))}
        </div>
        <Button type="button" variant="ghost" size="sm" className="mt-2" onClick={() => setRows([...rows, newRow()])} disabled={rows.length >= 30}>
          <Plus className="h-4 w-4" />Add exercise
        </Button>
      </div>

      <RestTimer compact />

      <Field label="Notes (optional)"><Textarea rows={2} maxLength={1000} value={form.notes} onChange={(e) => { const v = e.target.value; setForm((f) => ({ ...f, notes: v })) }} /></Field>
      <Button type="submit" className="w-full" loading={saving}>{workout ? 'Save changes' : 'Save workout'}</Button>
    </form>
  )
}
