import { BarChart3, Coffee, Cookie, Moon, Plus, Sun, Utensils } from 'lucide-react'
import { useCallback, useEffect, useState } from 'react'
import { Bar, BarChart, CartesianGrid, ReferenceLine, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { errorMessage } from '../api/client'
import { nutritionApi } from '../api/endpoints'
import ChartCard from '../components/ChartCard'
import { useChart } from '../components/chartTheme'
import DateSwitcher from '../components/DateSwitcher'
import FoodEntryCard from '../components/FoodEntryCard'
import FoodEntryForm from '../components/FoodEntryForm'
import { Button, Card, CardTitle, ConfirmationDialog, EmptyState, ErrorMessage, LoadingSpinner, Modal, PageHeader, ProgressBar } from '../components/ui'
import { addDays, isoDate, kcal, num, shortDate } from '../utils/format'

// Each meal gets its own icon and colour, like sections in a planner.
const MEALS = [
  ['BREAKFAST', 'Breakfast', Coffee, 'fat'], ['LUNCH', 'Lunch', Sun, 'energy'],
  ['DINNER', 'Dinner', Moon, 'train'], ['SNACK', 'Snacks', Cookie, 'weight'],
]

function Macro({ label, value, target, unit = 'g', color }) {
  const over = target != null && Number(value) > Number(target)
  return (
    <div>
      <div className="mb-1.5 flex items-baseline justify-between text-sm">
        <span className="text-ink-300">{label}</span>
        <span><span className="font-semibold">{num(value)}</span><span className="text-ink-400">{target != null ? ` / ${num(target)}` : ''} {unit}</span></span>
      </div>
      {target != null && <ProgressBar value={Number(value)} max={Number(target)} color={color} label={label} />}
      {target != null && (
        <p className={`mt-1 text-xs ${over ? 'text-amber-300' : 'text-ink-400'}`}>
          {over ? `${num(Number(value) - Number(target))} ${unit} over` : `${num(Number(target) - Number(value))} ${unit} left`}
        </p>
      )}
    </div>
  )
}

export default function Nutrition() {
  const chart = useChart()
  const [date, setDate] = useState(isoDate())
  const [day, setDay] = useState(null)
  const [history, setHistory] = useState([])
  const [error, setError] = useState('')
  const [formEntry, setFormEntry] = useState(undefined)   // undefined = closed, null = new, object = edit
  const [toDelete, setToDelete] = useState(null)
  const [deleting, setDeleting] = useState(false)

  const load = useCallback(() => {
    setError('')
    nutritionApi.daily(date).then(setDay).catch((e) => setError(errorMessage(e)))
    nutritionApi.history(addDays(isoDate(), -13), isoDate()).then(setHistory).catch(() => {})
  }, [date])

  useEffect(load, [load])

  const confirmDelete = async () => {
    setDeleting(true)
    try {
      await nutritionApi.remove(toDelete.id)
      setToDelete(null)
      load()
    } catch (e) {
      setError(errorMessage(e))
    } finally {
      setDeleting(false)
    }
  }

  const t = day?.targets
  const chartData = history.map((d) => ({ date: shortDate(d.date), calories: Number(d.totals.calories) }))

  return (
    <div className="space-y-6">
      <PageHeader icon={Utensils} tone="energy" title="Nutrition" subtitle="Log what you eat. Totals are worked out for you."
        actions={<Button onClick={() => setFormEntry(null)}><Plus className="h-4 w-4" />Add food</Button>} />

      <DateSwitcher date={date} onChange={setDate} />
      <ErrorMessage message={error} onRetry={load} />

      {!day ? <LoadingSpinner /> : (
        <>
          <Card accent="energy">
            <div className="grid gap-6 md:grid-cols-[1.2fr_2fr]">
              <div>
                <p className="text-sm text-ink-300">Calories</p>
                <p className="mt-1 font-display text-4xl font-bold tracking-tight">{num(day.totals.calories)}</p>
                <p className="text-sm text-ink-400">{t ? `of ${kcal(t.calories)} target` : 'Set up your profile for targets'}</p>
                {t && <div className="mt-3"><ProgressBar value={Number(day.totals.calories)} max={Number(t.calories)} color="bg-energy" label="Calories" /></div>}
                {day.remaining && (
                  <p className={`mt-2 text-sm ${Number(day.remaining.calories) < 0 ? 'text-amber-300' : 'text-brand-400'}`}>
                    {Number(day.remaining.calories) < 0 ? `${num(-day.remaining.calories)} kcal over` : `${num(day.remaining.calories)} kcal left`}
                  </p>
                )}
              </div>
              <div className="grid gap-5 sm:grid-cols-3">
                <Macro label="Protein" value={day.totals.proteinG} target={t?.proteinG} />
                <Macro label="Carbs" value={day.totals.carbsG} target={t?.carbsG} color="bg-carbs" />
                <Macro label="Fat" value={day.totals.fatG} target={t?.fatG} color="bg-fat" />
              </div>
            </div>
          </Card>

          {day.entries.length === 0 ? (
            <EmptyState icon={Utensils} title="Nothing logged for this day" text="Add breakfast, lunch, dinner or a snack to start counting."
              action={<Button onClick={() => setFormEntry(null)}><Plus className="h-4 w-4" />Add food</Button>} />
          ) : (
            <div className="grid gap-4 lg:grid-cols-2">
              {MEALS.map(([type, label, icon, tone]) => {
                const entries = day.entries.filter((e) => e.mealType === type)
                const total = entries.reduce((s, e) => s + Number(e.calories), 0)
                return (
                  <Card key={type} accent={tone}>
                    <CardTitle icon={icon} tone={tone} title={label}
                      subtitle={`${entries.length} ${entries.length === 1 ? 'item' : 'items'}`}
                      action={<span className="text-sm font-medium text-ink-200">{num(total)} kcal</span>} />
                    {entries.length === 0 ? <p className="text-sm text-ink-400">Nothing logged.</p> : (
                      <div className="space-y-2">
                        {entries.map((e) => <FoodEntryCard key={e.id} entry={e} onEdit={setFormEntry} onDelete={setToDelete} />)}
                      </div>
                    )}
                  </Card>
                )
              })}
            </div>
          )}
        </>
      )}

      <ChartCard title="Last 14 days" icon={BarChart3} tone="energy" subtitle={t ? `Daily calories · dashed line is your ${num(t.calories)} kcal target` : 'Daily calories'}
        isEmpty={chartData.every((d) => d.calories === 0)} empty="Your calorie history will appear here.">
        <div className="h-56">
          <ResponsiveContainer>
            <BarChart data={chartData} margin={{ left: -12, right: 8 }}>
              <CartesianGrid stroke={chart.grid} vertical={false} />
              <XAxis dataKey="date" tick={chart.tick} tickLine={false} axisLine={false} minTickGap={12} />
              <YAxis tick={chart.tick} tickLine={false} axisLine={false} width={56} />
              <Tooltip {...chart.tooltip} formatter={(v) => [kcal(v), 'Calories']} />
              {t && <ReferenceLine y={Number(t.calories)} stroke={chart.axis} strokeDasharray="4 4" ifOverflow="extendDomain" />}
              <Bar dataKey="calories" fill={chart.energy} radius={[6, 6, 0, 0]} maxBarSize={28} />
            </BarChart>
          </ResponsiveContainer>
        </div>
      </ChartCard>

      <Modal open={formEntry !== undefined} title={formEntry ? 'Edit food' : 'Add food'} onClose={() => setFormEntry(undefined)} wide>
        {formEntry !== undefined && (
          <FoodEntryForm key={formEntry?.id ?? 'new'} date={date} entry={formEntry}
            onSaved={() => { setFormEntry(undefined); load() }} />
        )}
      </Modal>
      <ConfirmationDialog open={Boolean(toDelete)} title="Delete this entry?" loading={deleting}
        message={toDelete ? `${toDelete.foodName} (${num(toDelete.calories)} kcal) will be removed from your log.` : ''}
        onConfirm={confirmDelete} onCancel={() => setToDelete(null)} />
    </div>
  )
}
