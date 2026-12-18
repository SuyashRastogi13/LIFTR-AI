import { BarChart3, Droplets, GlassWater, Target, Trash2 } from 'lucide-react'
import { useCallback, useEffect, useState } from 'react'
import { Bar, BarChart, CartesianGrid, ReferenceLine, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { errorMessage } from '../api/client'
import { hydrationApi } from '../api/endpoints'
import ChartCard from '../components/ChartCard'
import { useChart } from '../components/chartTheme'
import DateSwitcher from '../components/DateSwitcher'
import { Button, Card, CardTitle, ErrorMessage, Field, Input, LoadingSpinner, PageHeader } from '../components/ui'
import WaterTracker from '../components/WaterTracker'
import { addDays, isoDate, ml, num, shortDate, time } from '../utils/format'

/** Water logged on a past day is stamped at midday; today uses the current time. */
const stampFor = (date) => (date === isoDate() ? undefined : new Date(`${date}T12:00:00`).toISOString())

export default function Hydration() {
  const chart = useChart()
  const [date, setDate] = useState(isoDate())
  const [day, setDay] = useState(null)
  const [history, setHistory] = useState([])
  const [goal, setGoal] = useState('')
  const [adding, setAdding] = useState(false)
  const [savingGoal, setSavingGoal] = useState(false)
  const [error, setError] = useState('')

  const load = useCallback(() => {
    setError('')
    hydrationApi.daily(date).then((d) => { setDay(d); setGoal(String(d.goalMl)) }).catch((e) => setError(errorMessage(e)))
    hydrationApi.history(addDays(isoDate(), -13), isoDate()).then(setHistory).catch(() => {})
  }, [date])

  useEffect(load, [load])

  const add = async (amountMl) => {
    setAdding(true)
    try {
      await hydrationApi.add({ amountMl, consumedAt: stampFor(date) })
      load()
    } catch (e) {
      setError(errorMessage(e))
    } finally {
      setAdding(false)
    }
  }

  const remove = async (id) => {
    try {
      await hydrationApi.remove(id)
      load()
    } catch (e) {
      setError(errorMessage(e))
    }
  }

  const saveGoal = async (e) => {
    e.preventDefault()
    setSavingGoal(true)
    try {
      await hydrationApi.setGoal(Number(goal))
      load()
    } catch (err) {
      setError(errorMessage(err, 'Goal must be between 500 and 8000 ml.'))
    } finally {
      setSavingGoal(false)
    }
  }

  const chartData = history.map((d) => ({ date: shortDate(d.date), litres: d.totalMl / 1000 }))

  return (
    <div className="space-y-6">
      <PageHeader icon={Droplets} tone="water" title="Hydration" subtitle="Tap to log a drink. Set a goal that suits your day." />
      <DateSwitcher date={date} onChange={setDate} />
      <ErrorMessage message={error} onRetry={load} />

      {!day ? <LoadingSpinner /> : (
        <div className="grid gap-6 lg:grid-cols-[1.4fr_1fr]">
          <Card accent="water"><WaterTracker totalMl={day.totalMl} goalMl={day.goalMl} onAdd={add} adding={adding} /></Card>
          <Card accent="carbs">
            <CardTitle icon={GlassWater} tone="carbs" title={`Logged ${date === isoDate() ? 'today' : 'this day'}`} />
            {day.entries.length === 0 ? <p className="text-sm text-ink-400">No water logged yet.</p> : (
              <ul className="space-y-2">
                {[...day.entries].reverse().map((e) => (
                  <li key={e.id} className="flex items-center justify-between rounded-xl bg-ink-800 px-3 py-2 text-sm">
                    <span>{ml(e.amountMl)} <span className="text-ink-400">· {time(e.consumedAt)}</span></span>
                    <button onClick={() => remove(e.id)} className="rounded-lg p-1 text-ink-400 hover:bg-red-500/15 hover:text-red-300" aria-label={`Remove ${e.amountMl} ml`}>
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </Card>
        </div>
      )}

      <div className="grid gap-6 lg:grid-cols-[1.4fr_1fr]">
        <ChartCard title="Last 14 days" icon={BarChart3} tone="water" subtitle="Litres per day · dashed line is your goal" isEmpty={chartData.every((d) => d.litres === 0)} empty="Your hydration history will appear here.">
          <div className="h-56"><ResponsiveContainer>
            <BarChart data={chartData} margin={{ left: -16, right: 8 }}>
              <CartesianGrid stroke={chart.grid} vertical={false} />
              <XAxis dataKey="date" tick={chart.tick} tickLine={false} axisLine={false} minTickGap={12} />
              <YAxis tick={chart.tick} tickLine={false} axisLine={false} tickFormatter={(v) => `${num(v, 1)} L`} width={56} />
              <Tooltip {...chart.tooltip} formatter={(v) => [`${num(v, 2)} L`, 'Water']} />
              {day && <ReferenceLine y={day.goalMl / 1000} stroke={chart.axis} strokeDasharray="4 4" ifOverflow="extendDomain" />}
              <Bar dataKey="litres" fill={chart.water} radius={[6, 6, 0, 0]} maxBarSize={28} />
            </BarChart>
          </ResponsiveContainer></div>
        </ChartCard>
        <Card accent="brand">
          <CardTitle icon={Target} tone="brand" title="Daily goal" />
          <p className="text-sm text-ink-300">Needs change with heat, training and diet. Pick a number that’s comfortable; more isn’t always better.</p>
          <form onSubmit={saveGoal} className="mt-4 flex items-end gap-2">
            <Field label="Goal (ml)" className="flex-1"><Input type="number" min="500" max="8000" step="50" value={goal} onChange={(e) => setGoal(e.target.value)} /></Field>
            <Button type="submit" loading={savingGoal}>Save</Button>
          </form>
          <p className="mt-4 text-xs text-ink-400">Reminders aren’t part of this version.</p>
        </Card>
      </div>
    </div>
  )
}
