import { FlaskConical, Target } from 'lucide-react'
import { useEffect, useState } from 'react'
import { errorMessage } from '../api/client'
import { hydrationApi } from '../api/endpoints'
import { ml, num } from '../utils/format'
import { Button, Card, CardTitle, ErrorMessage, Field, Input } from './ui'

/**
 * Daily goal: the user's own number, plus a suggestion worked out from body
 * weight (35 ml/kg, + about 750 ml when taking creatine). The suggestion is
 * only applied when the user presses "Use".
 */
export default function HydrationGoalCard({ goalMl, onChanged }) {
  const [goal, setGoal] = useState(String(goalMl))
  const [suggestion, setSuggestion] = useState(null)
  const [saving, setSaving] = useState(false)
  const [toggling, setToggling] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => { setGoal(String(goalMl)) }, [goalMl])
  useEffect(() => { hydrationApi.goalSuggestion().then(setSuggestion).catch(() => {}) }, [goalMl])

  const save = async (value) => {
    setSaving(true)
    setError('')
    try {
      await hydrationApi.setGoal(Number(value))
      onChanged()
    } catch (err) {
      setError(errorMessage(err, 'Goal must be between 500 and 8000 ml.'))
    } finally {
      setSaving(false)
    }
  }

  const toggleCreatine = async () => {
    setToggling(true)
    setError('')
    try {
      setSuggestion(await hydrationApi.setCreatine(!suggestion.takesCreatine))
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setToggling(false)
    }
  }

  const differs = suggestion && suggestion.suggestedMl !== goalMl

  return (
    <Card accent="brand">
      <CardTitle icon={Target} tone="brand" title="Daily goal" subtitle={`Now ${ml(goalMl)}`} />
      <ErrorMessage message={error} />

      {suggestion && (
        <div className="mb-4 space-y-3">
          <label className="flex cursor-pointer items-center justify-between gap-3 rounded-xl border border-ink-700 bg-ink-800 px-3 py-2.5">
            <span className="flex items-center gap-2.5 text-sm">
              <FlaskConical className="h-4 w-4 text-weight" aria-hidden />
              I take creatine
            </span>
            {/* A real checkbox (keyboard and screen-reader friendly) drawn as a switch. */}
            <input type="checkbox" role="switch" className="peer sr-only" checked={suggestion.takesCreatine}
              disabled={toggling} onChange={toggleCreatine} />
            <span aria-hidden className="relative h-6 w-11 rounded-full bg-ink-600 transition-colors peer-checked:bg-brand-400 peer-focus-visible:outline-2 peer-focus-visible:outline-brand-400 after:absolute after:left-0.5 after:top-0.5 after:h-5 after:w-5 after:rounded-full after:bg-white after:shadow after:transition-transform peer-checked:after:translate-x-5" />
          </label>

          <div className="rounded-xl border border-water/25 bg-water/5 p-3">
            <p className="text-xs text-ink-400">Suggested for {num(suggestion.weightKg, 1)} kg{suggestion.takesCreatine ? ' with creatine' : ''}</p>
            <div className="mt-1 flex flex-wrap items-center justify-between gap-2">
              <p className="font-display text-2xl font-semibold text-water">{ml(suggestion.suggestedMl)}</p>
              {differs
                ? <Button size="sm" variant="secondary" loading={saving} onClick={() => save(suggestion.suggestedMl)}>Use {ml(suggestion.suggestedMl)}</Button>
                : <span className="text-xs font-medium text-brand-400">This is your goal</span>}
            </div>
            <p className="mt-1 text-xs text-ink-400">
              {ml(suggestion.baseMl)} from body weight{suggestion.creatineExtraMl > 0 ? ` + ${ml(suggestion.creatineExtraMl)} for creatine` : ''}.
              {' '}{suggestion.note.split('. ').slice(-2).join('. ')}
            </p>
          </div>
        </div>
      )}

      <form onSubmit={(e) => { e.preventDefault(); save(goal) }} className="flex items-end gap-2">
        <Field label="Or set your own (ml)" className="flex-1">
          <Input type="number" min="500" max="8000" step="50" value={goal} onChange={(e) => setGoal(e.target.value)} />
        </Field>
        <Button type="submit" loading={saving}>Save</Button>
      </form>
    </Card>
  )
}
