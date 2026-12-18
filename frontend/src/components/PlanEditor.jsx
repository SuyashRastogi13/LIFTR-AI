import { Plus, Trash2 } from 'lucide-react'
import { useState } from 'react'
import { errorMessage, fieldErrors } from '../api/client'
import { planApi } from '../api/endpoints'
import { titleCase } from '../utils/format'
import ExercisePicker from './ExercisePicker'
import { Button, ErrorMessage, Field, Input, Textarea } from './ui'

const DAYS = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY']
let seq = 0
const key = () => `k${++seq}`
const newItem = () => ({ key: key(), exerciseId: null, sets: 3, reps: '8-12', targetWeightKg: '', restSeconds: 90 })

/**
 * Edit a plan before saving. `plan` can be an existing plan, a template, or an AI draft:
 * they all have the same shape, so one editor handles all three.
 */
export default function PlanEditor({ plan, onSaved }) {
  const [name, setName] = useState(plan?.name ?? '')
  const [description, setDescription] = useState(plan?.description ?? '')
  const [active, setActive] = useState(plan?.active ?? true)
  const [days, setDays] = useState(() => (plan?.days ?? [{ dayOfWeek: 'MONDAY', exercises: [] }]).map((d) => ({
    key: key(), dayOfWeek: d.dayOfWeek,
    exercises: d.exercises.length ? d.exercises.map((e) => ({
      key: key(), exerciseId: e.exerciseId, sets: e.sets, reps: e.reps, targetWeightKg: e.targetWeightKg ?? '', restSeconds: e.restSeconds ?? '',
    })) : [newItem()],
  })))
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  const usedDays = days.map((d) => d.dayOfWeek)
  const setDay = (k, patch) => setDays(days.map((d) => (d.key === k ? { ...d, ...patch } : d)))
  const setItem = (dk, ik, patch) => setDays(days.map((d) => (d.key !== dk ? d
    : { ...d, exercises: d.exercises.map((e) => (e.key === ik ? { ...e, ...patch } : e)) })))

  const submit = async (e) => {
    e.preventDefault()
    setError('')
    if (!name.trim()) return setError('Give the plan a name.')
    if (days.some((d) => d.exercises.some((x) => !x.exerciseId))) return setError('Choose an exercise in every row, or remove empty rows.')
    const body = {
      name, description, active,
      source: plan?.id ? plan.source : (plan?.source ?? 'CUSTOM'),
      days: days.map((d) => ({
        dayOfWeek: d.dayOfWeek,
        exercises: d.exercises.map((x) => ({
          exerciseId: x.exerciseId, sets: Number(x.sets), reps: String(x.reps).trim(),
          targetWeightKg: x.targetWeightKg === '' ? null : Number(x.targetWeightKg),
          restSeconds: x.restSeconds === '' ? null : Number(x.restSeconds),
        })),
      })),
    }
    setSaving(true)
    try {
      const saved = plan?.id ? await planApi.update(plan.id, body) : await planApi.create(body)
      onSaved(saved)
    } catch (err) {
      const fields = fieldErrors(err)
      const first = Object.entries(fields)[0]
      setError(first && first[0].includes('reps') ? 'Reps must be a number like 10 or a range like 8-12.' : errorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  return (
    <form onSubmit={submit} className="space-y-5" noValidate>
      <ErrorMessage message={error} />
      <Field label="Plan name"><Input value={name} onChange={(e) => setName(e.target.value)} maxLength={100} /></Field>
      <Field label="Description (optional)"><Textarea rows={2} maxLength={1000} value={description} onChange={(e) => setDescription(e.target.value)} /></Field>
      <label className="flex items-center gap-2 text-sm">
        <input type="checkbox" className="h-4 w-4 accent-brand-400" checked={active} onChange={(e) => setActive(e.target.checked)} />
        Make this my active plan (shows on the dashboard as today’s workout)
      </label>

      {days.map((d) => (
        <div key={d.key} className="rounded-2xl border border-ink-700 p-3">
          <div className="mb-3 flex items-center gap-2">
            <select value={d.dayOfWeek} onChange={(e) => setDay(d.key, { dayOfWeek: e.target.value })}
              className="h-9 rounded-lg border border-ink-600 bg-ink-800 px-2 text-sm font-medium">
              {DAYS.map((day) => <option key={day} value={day} disabled={day !== d.dayOfWeek && usedDays.includes(day)}>{titleCase(day)}</option>)}
            </select>
            <span className="flex-1" />
            <Button type="button" variant="ghost" size="sm" disabled={days.length === 1} onClick={() => setDays(days.filter((x) => x.key !== d.key))}>Remove day</Button>
          </div>
          <div className="mb-1 hidden grid-cols-[1fr_56px_72px_72px_64px_32px] gap-2 px-1 text-xs text-ink-400 sm:grid">
            <span>Exercise</span><span>Sets</span><span>Reps</span><span>Target kg</span><span>Rest s</span><span />
          </div>
          <div className="space-y-2">
            {d.exercises.map((x) => (
              <div key={x.key} className="grid grid-cols-4 gap-2 sm:grid-cols-[1fr_56px_72px_72px_64px_32px]">
                <ExercisePicker value={x.exerciseId} onChange={(id) => setItem(d.key, x.key, { exerciseId: id })} className="col-span-4 sm:col-span-1" />
                <Input aria-label="Sets" type="number" min="1" max="10" value={x.sets} onChange={(e) => setItem(d.key, x.key, { sets: e.target.value })} />
                <Input aria-label="Reps" value={x.reps} onChange={(e) => setItem(d.key, x.key, { reps: e.target.value })} />
                <Input aria-label="Target weight in kg" type="number" min="0" step="0.5" placeholder="–" value={x.targetWeightKg} onChange={(e) => setItem(d.key, x.key, { targetWeightKg: e.target.value })} />
                <div className="flex gap-2 sm:contents">
                  <Input aria-label="Rest in seconds" type="number" min="15" max="600" placeholder="–" value={x.restSeconds} onChange={(e) => setItem(d.key, x.key, { restSeconds: e.target.value })} />
                  <button type="button" disabled={d.exercises.length === 1} onClick={() => setDay(d.key, { exercises: d.exercises.filter((y) => y.key !== x.key) })}
                    className="grid h-10 w-8 shrink-0 place-items-center rounded-lg text-ink-400 hover:bg-red-500/15 hover:text-red-300 disabled:opacity-30" aria-label="Remove exercise">
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </div>
            ))}
          </div>
          <Button type="button" variant="ghost" size="sm" className="mt-2" disabled={d.exercises.length >= 12}
            onClick={() => setDay(d.key, { exercises: [...d.exercises, newItem()] })}><Plus className="h-4 w-4" />Add exercise</Button>
        </div>
      ))}

      <Button type="button" variant="secondary" size="sm" disabled={days.length >= 7}
        onClick={() => setDays([...days, { key: key(), dayOfWeek: DAYS.find((x) => !usedDays.includes(x)), exercises: [newItem()] }])}>
        <Plus className="h-4 w-4" />Add training day
      </Button>
      <Button type="submit" className="w-full" loading={saving}>{plan?.id ? 'Save plan' : 'Save as my plan'}</Button>
    </form>
  )
}
