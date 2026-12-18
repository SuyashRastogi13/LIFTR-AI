import { Check, ChefHat, Coffee, Cookie, Flame, Moon, Plus, Sparkles, Sun } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { errorMessage } from '../api/client'
import { aiApi, nutritionApi } from '../api/endpoints'
import { Button, Card, CardTitle, EmptyState, ErrorMessage, Field, IconTile, Input, PageHeader, Tabs } from '../components/ui'
import { num } from '../utils/format'

const MEALS = [
  { value: 'BREAKFAST', label: 'Breakfast', icon: Coffee, tone: 'fat' },
  { value: 'LUNCH', label: 'Lunch', icon: Sun, tone: 'energy' },
  { value: 'DINNER', label: 'Dinner', icon: Moon, tone: 'train' },
  { value: 'SNACK', label: 'Snack', icon: Cookie, tone: 'weight' },
]
// One colour per idea card, like the coloured course cards in the design reference.
const CARD_TONES = ['brand', 'carbs', 'weight']

function Macro({ label, value, color }) {
  return (
    <div className="rounded-xl bg-ink-800 px-3 py-2 text-center">
      <p className={`font-display text-base font-semibold ${color}`}>{num(value)}{label === 'kcal' ? '' : ' g'}</p>
      <p className="text-[11px] text-ink-400">{label}</p>
    </div>
  )
}

function IdeaCard({ idea, tone, mealType, onLogged }) {
  const [state, setState] = useState('idle') // idle | saving | done
  const [error, setError] = useState('')

  // Logging is always the user's choice: the AI never writes to the food log itself.
  const log = async () => {
    setState('saving')
    setError('')
    try {
      await nutritionApi.create({
        foodName: idea.name.slice(0, 120), mealType, servings: 1,
        calories: idea.calories, proteinG: idea.proteinG, carbsG: idea.carbsG, fatG: idea.fatG,
      })
      setState('done')
      onLogged()
    } catch (err) {
      setError(errorMessage(err))
      setState('idle')
    }
  }

  return (
    <Card accent={tone} className="flex flex-col">
      <h3 className="font-display text-lg font-semibold leading-snug">{idea.name}</h3>
      {idea.description && <p className="mt-1 text-sm text-ink-300">{idea.description}</p>}
      <div className="mt-4 grid grid-cols-4 gap-2">
        <Macro label="kcal" value={idea.calories} color="text-energy" />
        <Macro label="protein" value={idea.proteinG} color="text-brand-400" />
        <Macro label="carbs" value={idea.carbsG} color="text-carbs" />
        <Macro label="fat" value={idea.fatG} color="text-fat" />
      </div>
      {idea.ingredients?.length > 0 && (
        <ul className="mt-4 flex-1 space-y-1 text-sm text-ink-200">
          {idea.ingredients.map((i) => (
            <li key={i} className="flex gap-2"><span className="mt-2 h-1.5 w-1.5 shrink-0 rounded-full bg-ink-400" />{i}</li>
          ))}
        </ul>
      )}
      <ErrorMessage message={error} />
      <div className="mt-5">
        {state === 'done' ? (
          <p className="flex items-center justify-center gap-2 rounded-xl bg-brand-400/10 py-2 text-sm font-medium text-brand-400">
            <Check className="h-4 w-4" /> Logged · <Link to="/nutrition" className="underline">see your log</Link>
          </p>
        ) : (
          <Button variant="secondary" className="w-full" loading={state === 'saving'} onClick={log}>
            <Plus className="h-4 w-4" /> Log this meal
          </Button>
        )}
      </div>
    </Card>
  )
}

export default function Meals() {
  const [mealType, setMealType] = useState(() => {
    const h = new Date().getHours()
    return h < 11 ? 'BREAKFAST' : h < 16 ? 'LUNCH' : h < 19 ? 'SNACK' : 'DINNER'
  })
  const [note, setNote] = useState('')
  const [result, setResult] = useState(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [logged, setLogged] = useState(0)

  const meal = MEALS.find((m) => m.value === mealType)

  const generate = async (e) => {
    e.preventDefault()
    setLoading(true)
    setError('')
    try {
      setResult(await aiApi.mealIdeas(mealType, note.trim() || null))
      setLogged(0)
    } catch (err) {
      setError(err.code === 'ECONNABORTED' ? 'That took too long. Try again.' : errorMessage(err))
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="space-y-6">
      <PageHeader icon={ChefHat} tone="energy" title="Meal ideas"
        subtitle="Three ideas that fit what’s left of today. You choose whether to log one." />

      <Card accent="energy">
        <form onSubmit={generate} className="space-y-4" noValidate>
          <div className="flex flex-wrap items-center justify-between gap-3">
            <Tabs value={mealType} onChange={(v) => { setMealType(v); setResult(null) }}
              options={MEALS.map((m) => ({ value: m.value, label: m.label }))} />
            <IconTile icon={meal.icon} tone={meal.tone} size="md" />
          </div>
          <Field label="Anything to keep in mind? (optional)" hint={`${note.length}/200`}>
            <Input maxLength={200} value={note} onChange={(e) => setNote(e.target.value)} placeholder="e.g. quick, no oven, I have paneer and spinach" />
          </Field>
          <ErrorMessage message={error} />
          <Button type="submit" loading={loading} className="w-full sm:w-auto"><Sparkles className="h-4 w-4" /> Get {meal.label.toLowerCase()} ideas</Button>
          <p className="text-xs text-ink-400">Ideas follow your diet preference and restrictions from Settings. Values are estimates.</p>
        </form>
      </Card>

      {result && (
        <>
          {/* Summary banner, in the style of the reference's tinted hero with stat chips. */}
          <section className="flex flex-wrap items-center gap-3 rounded-2xl border border-energy/20 bg-energy/5 p-4">
            <IconTile icon={Flame} tone="energy" size="md" />
            <div className="mr-auto">
              <p className="font-display font-semibold">Aimed at about {num(result.aimCalories)} kcal each</p>
              <p className="text-xs text-ink-400">{result.message}</p>
            </div>
            {result.leftCalories != null && (
              <span className="rounded-xl border border-ink-700 bg-ink-900 px-3 py-2 text-sm shadow-sm">
                <span className="text-ink-400">Left today </span>
                <span className="font-semibold">{result.leftCalories < 0 ? `${num(-result.leftCalories)} kcal over` : `${num(result.leftCalories)} kcal`}</span>
              </span>
            )}
            {result.leftProteinG != null && (
              <span className="rounded-xl border border-ink-700 bg-ink-900 px-3 py-2 text-sm shadow-sm">
                <span className="text-ink-400">Protein left </span><span className="font-semibold">{num(Math.max(0, result.leftProteinG))} g</span>
              </span>
            )}
            {logged > 0 && <span className="rounded-xl bg-brand-400/10 px-3 py-2 text-sm font-medium text-brand-400">{logged} logged</span>}
          </section>

          {result.ideas.length === 0 ? (
            <EmptyState icon={ChefHat} title="No ideas for this meal" text="Try another meal or change the note." />
          ) : (
            <div className="grid gap-5 md:grid-cols-3">
              {result.ideas.map((idea, i) => (
                <IdeaCard key={`${idea.name}-${i}`} idea={idea} tone={CARD_TONES[i % CARD_TONES.length]} mealType={mealType}
                  onLogged={() => setLogged((n) => n + 1)} />
              ))}
            </div>
          )}
        </>
      )}

      {!result && !loading && (
        <Card>
          <CardTitle icon={Sparkles} tone="brand" title="How it works" />
          <ul className="space-y-2 text-sm text-ink-300">
            <li>1. Pick a meal. LIFTR checks how many calories and how much protein you have left today.</li>
            <li>2. You get three ideas that fit, using your diet preference and restrictions.</li>
            <li>3. Press “Log this meal” on the one you eat. Nothing is added to your log unless you do.</li>
          </ul>
        </Card>
      )}
    </div>
  )
}
