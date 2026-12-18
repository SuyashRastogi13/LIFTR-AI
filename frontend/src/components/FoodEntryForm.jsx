import { Search } from 'lucide-react'
import { useEffect, useState } from 'react'
import { errorMessage, fieldErrors } from '../api/client'
import { nutritionApi } from '../api/endpoints'
import { num } from '../utils/format'
import { Button, ErrorMessage, Field, Input, Select, Tabs } from './ui'

const MEALS = [
  { value: 'BREAKFAST', label: 'Breakfast' }, { value: 'LUNCH', label: 'Lunch' },
  { value: 'DINNER', label: 'Dinner' }, { value: 'SNACK', label: 'Snack' },
]

const guessMeal = () => {
  const h = new Date().getHours()
  return h < 11 ? 'BREAKFAST' : h < 16 ? 'LUNCH' : h < 22 ? 'DINNER' : 'SNACK'
}

/** Time on the chosen day: now if the day is today, otherwise midday. */
const consumedAtFor = (date) => {
  const [y, m, d] = date.split('-').map(Number)
  const now = new Date()
  const sameDay = now.getFullYear() === y && now.getMonth() === m - 1 && now.getDate() === d
  return (sameDay ? now : new Date(y, m - 1, d, 12, 0)).toISOString()
}

/** Add or edit a food entry. Pick from the database, or enter a custom food. */
export default function FoodEntryForm({ date, entry, onSaved }) {
  const editing = Boolean(entry)
  const [mode, setMode] = useState(entry && !entry.foodId ? 'custom' : 'search')
  const [query, setQuery] = useState('')
  const [results, setResults] = useState([])
  const [food, setFood] = useState(entry?.foodId ? { id: entry.foodId, name: entry.foodName } : null)
  const perServing = (v) => (entry ? Number(v) / Number(entry.servings) : '')
  const [form, setForm] = useState({
    mealType: entry?.mealType ?? guessMeal(),
    servings: entry ? Number(entry.servings) : 1,
    foodName: entry && !entry.foodId ? entry.foodName : '',
    calories: entry && !entry.foodId ? num(perServing(entry.calories), 1) : '',
    proteinG: entry && !entry.foodId ? num(perServing(entry.proteinG), 1) : '',
    carbsG: entry && !entry.foodId ? num(perServing(entry.carbsG), 1) : '',
    fatG: entry && !entry.foodId ? num(perServing(entry.fatG), 1) : '',
  })
  const [errors, setErrors] = useState({})
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  // Debounced search: waits 250 ms after typing stops before calling the API.
  useEffect(() => {
    if (mode !== 'search') return undefined
    const id = setTimeout(() => {
      nutritionApi.searchFoods(query).then(setResults).catch(() => setResults([]))
    }, 250)
    return () => clearTimeout(id)
  }, [query, mode])

  // Functional update: always builds on the latest state, even when several
  // inputs change before React re-renders (fast typing, autofill).
  const set = (key) => (e) => {
    const { value } = e.target
    setForm((f) => ({ ...f, [key]: value }))
  }

  const submit = async (e) => {
    e.preventDefault()
    setErrors({})
    setError('')
    if (mode === 'search' && !food) {
      setError('Choose a food from the list first.')
      return
    }
    if (mode === 'custom') {
      // Check here first so the user gets a clear message without a round trip.
      // The backend validates again; the browser is never trusted.
      const missing = {}
      if (!form.foodName.trim()) missing.foodName = 'Enter a name'
      for (const k of ['calories', 'proteinG', 'carbsG', 'fatG']) {
        if (form[k] === '' || Number(form[k]) < 0) missing[k] = 'Enter 0 or more'
      }
      if (Object.keys(missing).length) {
        setErrors(missing)
        setError('Fill in the name, calories, protein, carbs and fat.')
        return
      }
    }
    const body = {
      mealType: form.mealType,
      servings: Number(form.servings),
      consumedAt: entry?.consumedAt ?? consumedAtFor(date),
      ...(mode === 'search'
        ? { foodId: food.id }
        : { foodName: form.foodName, calories: Number(form.calories), proteinG: Number(form.proteinG), carbsG: Number(form.carbsG), fatG: Number(form.fatG) }),
    }
    setSaving(true)
    try {
      const saved = editing ? await nutritionApi.update(entry.id, body) : await nutritionApi.create(body)
      onSaved(saved)
    } catch (err) {
      const fields = fieldErrors(err)
      setErrors(fields)
      // A rule that spans several fields comes back under its own key; show it on top.
      setError(fields.catalogueOrCompleteCustom ?? errorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  const selected = food && results.find((r) => r.id === food.id)

  return (
    <form onSubmit={submit} className="space-y-4" noValidate>
      <Tabs value={mode} onChange={setMode} options={[{ value: 'search', label: 'Food database' }, { value: 'custom', label: 'Custom food' }]} />
      <ErrorMessage message={error} />

      {mode === 'search' ? (
        <div>
          <div className="relative">
            <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-ink-400" />
            <Input className="pl-9" placeholder="Search foods, e.g. paneer, roti, banana" value={query} onChange={(e) => setQuery(e.target.value)} autoFocus />
          </div>
          <ul className="mt-2 max-h-52 overflow-y-auto rounded-xl border border-ink-700">
            {results.length === 0 && <li className="p-3 text-sm text-ink-400">No foods match. Try another word, or add it as a custom food.</li>}
            {results.map((f) => (
              <li key={f.id}>
                <button type="button" onClick={() => setFood(f)}
                  className={`flex w-full items-center justify-between gap-3 px-3 py-2 text-left text-sm hover:bg-ink-800 ${food?.id === f.id ? 'bg-brand-400/10 text-brand-400' : ''}`}>
                  <span><span className="font-medium">{f.name}</span><span className="block text-xs text-ink-400">{f.servingDesc}</span></span>
                  <span className="shrink-0 text-xs text-ink-300">{num(f.calories)} kcal · P {num(f.proteinG)} g</span>
                </button>
              </li>
            ))}
          </ul>
          {food && <p className="mt-2 text-xs text-ink-300">Selected: <span className="text-ink-100">{food.name}</span>{selected ? ` (${selected.servingDesc})` : ''}</p>}
          <p className="mt-1 text-xs text-ink-400">Database values are typical estimates. Real values depend on brand, recipe and portion.</p>
        </div>
      ) : (
        <div className="space-y-4">
          <Field label="Food name" error={errors.foodName}><Input value={form.foodName} onChange={set('foodName')} placeholder="e.g. Mom’s rajma" /></Field>
          <p className="text-xs text-ink-400">Values for one serving. Use the label or your best estimate.</p>
          <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
            <Field label="Calories" error={errors.calories}><Input type="number" inputMode="decimal" value={form.calories} onChange={set('calories')} /></Field>
            <Field label="Protein (g)" error={errors.proteinG}><Input type="number" inputMode="decimal" value={form.proteinG} onChange={set('proteinG')} /></Field>
            <Field label="Carbs (g)" error={errors.carbsG}><Input type="number" inputMode="decimal" value={form.carbsG} onChange={set('carbsG')} /></Field>
            <Field label="Fat (g)" error={errors.fatG}><Input type="number" inputMode="decimal" value={form.fatG} onChange={set('fatG')} /></Field>
          </div>
        </div>
      )}

      <div className="grid grid-cols-2 gap-3">
        <Field label="Meal"><Select value={form.mealType} onChange={set('mealType')} options={MEALS} /></Field>
        <Field label="Servings" error={errors.servings}><Input type="number" inputMode="decimal" step="0.25" min="0.1" value={form.servings} onChange={set('servings')} /></Field>
      </div>
      <Button type="submit" className="w-full" loading={saving}>{editing ? 'Save changes' : 'Add to log'}</Button>
    </form>
  )
}
