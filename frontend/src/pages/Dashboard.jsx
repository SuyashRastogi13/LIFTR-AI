import { Activity, ArrowRight, Bot, Droplets, Dumbbell, FileDown, LineChart as LineIcon, Plus, Scale, Utensils } from 'lucide-react'
import { useCallback, useEffect, useState } from 'react'
import { Link, useLocation } from 'react-router-dom'
import { Bar, BarChart, CartesianGrid, Cell, Line, LineChart, Pie, PieChart, ReferenceLine, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { errorMessage } from '../api/client'
import { achievementsApi, dashboardApi, exportApi } from '../api/endpoints'
import { saveBlob, summaryFileName } from '../utils/download'
import ChartCard from '../components/ChartCard'
import { useChart } from '../components/chartTheme'
import CalorieHeatmap from '../components/CalorieHeatmap'
import DashboardCard from '../components/DashboardCard'
import LevelCard from '../components/LevelCard'
import MonthlyExportPrompt from '../components/MonthlyExportPrompt'
import WeekBars from '../components/WeekBars'
import WelcomeTour from '../components/WelcomeTour'
import ProgressRing from '../components/ProgressRing'
import { Card, CardTitle, EmptyState, ErrorMessage, IconTile, LoadingSpinner, ProgressBar } from '../components/ui'
import { grams, kcal, kg, longDate, ml, num, shortDate, signed, time, titleCase } from '../utils/format'

const ACTIVITY_ICONS = { FOOD: Utensils, WATER: Droplets, WORKOUT: Dumbbell }
const ACTIVITY_TONES = { FOOD: 'energy', WATER: 'water', WORKOUT: 'train' }

export default function Dashboard() {
  const chart = useChart()
  const location = useLocation()
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  const [level, setLevel] = useState(null)
  const [saving, setSaving] = useState(false)
  const [summaryError, setSummaryError] = useState('')

  const downloadSummary = async () => {
    setSaving(true)
    setSummaryError('')
    try {
      saveBlob(await exportApi.monthPdf(), summaryFileName())
    } catch {
      setSummaryError('The summary couldn’t be made just now. Try again in a minute.')
    } finally {
      setSaving(false)
    }
  }

  const load = useCallback(() => {
    setError('')
    dashboardApi.summary().then(setData).catch((e) => setError(errorMessage(e)))
    achievementsApi.summary().then(setLevel).catch(() => setLevel(null))
  }, [])

  useEffect(load, [load])

  if (error) return <ErrorMessage message={error} onRetry={load} />
  if (!data) return <LoadingSpinner />

  const { nutrition, hydration, workouts, weight } = data
  const t = nutrition.targets
  const firstName = data.fullName.split(' ')[0]

  const macroData = [
    { name: 'Protein', value: Number(nutrition.totals.proteinG) * 4, grams: nutrition.totals.proteinG, color: chart.brand },
    { name: 'Carbs', value: Number(nutrition.totals.carbsG) * 4, grams: nutrition.totals.carbsG, color: chart.carbs },
    { name: 'Fat', value: Number(nutrition.totals.fatG) * 9, grams: nutrition.totals.fatG, color: chart.amber },
  ]
  const caloriesData = data.caloriesLast7Days.map((d) => ({ date: shortDate(d.date), calories: Number(d.totals.calories) }))
  const waterData = data.hydrationLast7Days.map((d) => ({ date: shortDate(d.date), litres: d.totalMl / 1000 }))
  const weekData = workouts.last8Weeks.map((w) => ({ week: shortDate(w.weekStart), workouts: w.workouts }))
  const weightData = weight.last90Days.map((p) => ({ date: shortDate(p.date), weight: Number(p.weightKg) }))

  return (
    <div className="space-y-6">
      <WelcomeTour />
      <MonthlyExportPrompt />
      {/* Today panel: the one bold element on the page. Rings fill as the day's logs add up. */}
      <div className="grid gap-4 lg:grid-cols-3">
        <section className="relative overflow-hidden rounded-3xl bg-gradient-to-br from-hero-from to-hero-to p-6 text-white shadow-lg shadow-emerald-950/10 sm:p-7 lg:col-span-2">
          <div className="pointer-events-none absolute -right-24 -top-24 h-72 w-72 rounded-full border-[28px] border-white/5" aria-hidden />
          <div className="pointer-events-none absolute -bottom-32 right-24 h-64 w-64 rounded-full border-[20px] border-white/5" aria-hidden />
          <div className="relative flex flex-wrap items-start justify-between gap-4">
            <div>
              <p className="text-sm text-emerald-100/80">{longDate(data.date)}</p>
              <h1 className="mt-1 font-display text-3xl font-bold tracking-tight">
                {location.state?.welcome ? `Welcome, ${firstName}` : `Hi, ${firstName}`}
              </h1>
              {data.goal && <span className="mt-2 inline-block rounded-full bg-white/12 px-3 py-1 text-xs text-emerald-50">Goal: {titleCase(data.goal)}</span>}
            </div>
            <div className="flex flex-wrap gap-2">
              <Link to="/nutrition" className="inline-flex h-10 items-center gap-2 rounded-xl bg-white px-4 text-sm font-medium text-emerald-900 hover:bg-emerald-50"><Plus className="h-4 w-4" />Log food</Link>
              <Link to="/workouts" className="inline-flex h-10 items-center gap-2 rounded-xl bg-white/12 px-4 text-sm font-medium text-white hover:bg-white/20"><Dumbbell className="h-4 w-4" />Log workout</Link>
              <button type="button" onClick={downloadSummary} disabled={saving} title="A PDF of this month so far, from the 1st to today"
                className="inline-flex h-10 items-center gap-2 rounded-xl bg-white/12 px-4 text-sm font-medium text-white hover:bg-white/20 disabled:opacity-60">
                <FileDown className="h-4 w-4" />{saving ? 'Preparing…' : 'Download summary'}
              </button>
            </div>
          </div>
          <div className="relative mt-7 grid grid-cols-3 gap-3 sm:gap-6">
            {[
              { label: 'Calories', value: Number(nutrition.totals.calories), max: t ? Number(t.calories) : 0, color: '#fdba74', shown: num(nutrition.totals.calories), of: t ? `of ${num(t.calories)} kcal` : 'no target' },
              { label: 'Protein', value: Number(nutrition.totals.proteinG), max: t ? Number(t.proteinG) : 0, color: '#6ee7b7', shown: grams(nutrition.totals.proteinG), of: t ? `of ${grams(t.proteinG)}` : 'no target' },
              { label: 'Water', value: hydration.totalMl, max: hydration.goalMl, color: '#67e8f9', shown: ml(hydration.totalMl), of: `of ${ml(hydration.goalMl)}` },
            ].map((r) => (
              <div key={r.label} className="flex flex-col items-center gap-2 text-center sm:flex-row sm:text-left">
                <ProgressRing value={r.value} max={r.max} color={r.color} label={r.label} size={84} stroke={8}>
                  <span className="text-sm font-semibold">{r.max > 0 ? `${Math.min(999, Math.round((r.value / r.max) * 100))}%` : '–'}</span>
                </ProgressRing>
                <div>
                  <p className="text-xs text-emerald-100/80">{r.label}</p>
                  <p className="font-display text-lg font-semibold leading-tight">{r.shown}</p>
                  <p className="text-xs text-emerald-100/70">{r.of}</p>
                </div>
              </div>
            ))}
          </div>
        </section>

        <div className="grid grid-cols-2 gap-4 lg:grid-cols-1">
          <DashboardCard icon={Scale} tone="weight" label="Current weight" value={weight.currentKg ? kg(weight.currentKg) : '–'}
            sub={weight.changeLast30DaysKg != null ? `${signed(weight.changeLast30DaysKg, 'kg')} in 30 days` : 'Log weight in Progress'} />
          <DashboardCard icon={Dumbbell} tone="train" label="Workouts this week" value={workouts.thisWeek}
            sub={workouts.streakWeeks > 0 ? `${workouts.streakWeeks}-week streak` : 'Start a streak this week'} />
        </div>
      </div>

      {summaryError && <ErrorMessage message={summaryError} />}
      {level && <LevelCard data={level} link />}

      <div className="grid gap-6 lg:grid-cols-3">
        {/* Today's workout */}
        <Card accent="train" className="lg:col-span-1">
          <CardTitle icon={Dumbbell} tone="train" title="Today’s workout"
            action={<Link to="/plans" className="text-xs font-medium text-train hover:underline">Plans</Link>} />
          {data.todayWorkout ? (
            <>
              <p className="text-sm text-ink-300">{data.todayWorkout.planName} · {titleCase(data.todayWorkout.dayOfWeek)}</p>
              <ul className="mt-3 space-y-2">
                {data.todayWorkout.exercises.map((e) => (
                  <li key={e.exerciseId} className="flex items-center justify-between rounded-xl bg-ink-800 px-3 py-2 text-sm">
                    <span>{e.exerciseName}</span>
                    <span className="text-ink-300">{e.sets} × {e.reps}</span>
                  </li>
                ))}
              </ul>
              <Link to="/plans" className="mt-4 inline-flex items-center gap-1 text-sm font-medium text-brand-400 hover:underline">
                Mark as done in Plans <ArrowRight className="h-4 w-4" />
              </Link>
            </>
          ) : (
            <EmptyState icon={Dumbbell} title="Nothing planned today"
              text="Pick a plan and set it active to see the day’s workout here."
              action={<Link to="/plans" className="text-sm font-medium text-brand-400 hover:underline">Choose a plan</Link>} />
          )}
        </Card>

        {/* Nutrition summary */}
        <Card accent="energy">
          <CardTitle icon={Utensils} tone="energy" title="Today’s nutrition"
            action={<Link to="/nutrition" className="text-xs font-medium text-energy hover:underline">Open log</Link>} />
          {nutrition.entryCount === 0 ? (
            <EmptyState icon={Utensils} title="No food logged yet" text="Add your first meal to see calories and macros."
              action={<Link to="/nutrition" className="text-sm font-medium text-brand-400 hover:underline">Log a meal</Link>} />
          ) : (
            <div className="flex items-center gap-4">
              <div className="h-36 w-36 shrink-0">
                <ResponsiveContainer>
                  <PieChart>
                    <Pie data={macroData} dataKey="value" innerRadius={42} outerRadius={64} paddingAngle={3} stroke="none">
                      {macroData.map((m) => <Cell key={m.name} fill={m.color} />)}
                    </Pie>
                    <Tooltip {...chart.tooltip} formatter={(v, n, p) => [`${grams(p.payload.grams)} · ${num(v)} kcal`, n]} />
                  </PieChart>
                </ResponsiveContainer>
              </div>
              <ul className="flex-1 space-y-3 text-sm">
                {macroData.map((m) => {
                  const target = t ? { Protein: t.proteinG, Carbs: t.carbsG, Fat: t.fatG }[m.name] : null
                  return (
                    <li key={m.name}>
                      <div className="mb-1 flex justify-between">
                        <span className="flex items-center gap-2"><span className="h-2 w-2 rounded-full" style={{ background: m.color }} />{m.name}</span>
                        <span className="text-ink-300">{num(m.grams)}{target ? ` / ${num(target)}` : ''} g</span>
                      </div>
                      {target && <ProgressBar value={Number(m.grams)} max={Number(target)} label={m.name} color={{ Protein: 'bg-brand-400', Carbs: 'bg-carbs', Fat: 'bg-fat' }[m.name]} />}
                    </li>
                  )
                })}
              </ul>
            </div>
          )}
        </Card>

        {/* Recent activity */}
        <Card accent="weight">
          <CardTitle icon={Activity} tone="weight" title="Recent activity" />
          {data.recentActivity.length === 0 ? (
            <EmptyState icon={Activity} title="Nothing yet" text="Your meals, water and workouts will show up here." />
          ) : (
            <ul className="space-y-3">
              {data.recentActivity.map((a, i) => {
                const Icon = ACTIVITY_ICONS[a.type] ?? Activity
                return (
                  <li key={i} className="flex items-center gap-3 text-sm">
                    <IconTile icon={Icon} tone={ACTIVITY_TONES[a.type] ?? 'brand'} size="sm" />
                    <span className="min-w-0 flex-1 truncate">{a.title}</span>
                    <span className="shrink-0 text-xs text-ink-400">{a.type === 'WORKOUT' ? 'workout' : time(a.at)}</span>
                  </li>
                )
              })}
            </ul>
          )}
        </Card>
      </div>

      {/* Consistency: real logged days only */}
      <div className="grid gap-6 lg:grid-cols-3">
        <CalorieHeatmap targetCalories={t?.calories} className="lg:col-span-2" />
        <WeekBars caloriesDays={data.caloriesLast7Days} waterDays={data.hydrationLast7Days} targets={t} waterGoalMl={hydration.goalMl} />
      </div>

      {/* Charts */}
      <div className="grid gap-6 lg:grid-cols-2">
        <ChartCard title="Weight" subtitle="Last 90 days" icon={LineIcon} tone="weight" isEmpty={weightData.length < 2}
          empty={<span>Log your weight on at least two days to see a trend.<br /><Link to="/progress" className="text-brand-400 hover:underline">Go to Progress</Link></span>}>
          <div className="h-56">
            <ResponsiveContainer>
              <LineChart data={weightData} margin={{ left: -12, right: 8 }}>
                <CartesianGrid stroke={chart.grid} vertical={false} />
                <XAxis dataKey="date" tick={chart.tick} tickLine={false} axisLine={false} minTickGap={24} />
                <YAxis tick={chart.tick} tickLine={false} axisLine={false} domain={['dataMin - 1', 'dataMax + 1']} unit=" kg" width={64} />
                <Tooltip {...chart.tooltip} formatter={(v) => [kg(v), 'Weight']} />
                <Line type="monotone" dataKey="weight" stroke={chart.weight} strokeWidth={2.5} dot={{ r: 3, fill: chart.weight }} />
              </LineChart>
            </ResponsiveContainer>
          </div>
        </ChartCard>

        <ChartCard title="Calories" icon={Utensils} tone="energy" subtitle={t ? `Last 7 days · target ${num(t.calories)} kcal` : 'Last 7 days'}
          isEmpty={caloriesData.every((d) => d.calories === 0)} empty="Log meals to see your daily calories.">
          <div className="h-56">
            <ResponsiveContainer>
              <BarChart data={caloriesData} margin={{ left: -12, right: 8 }}>
                <CartesianGrid stroke={chart.grid} vertical={false} />
                <XAxis dataKey="date" tick={chart.tick} tickLine={false} axisLine={false} />
                <YAxis tick={chart.tick} tickLine={false} axisLine={false} width={56} />
                <Tooltip {...chart.tooltip} formatter={(v) => [kcal(v), 'Calories']} />
                {t && <ReferenceLine y={Number(t.calories)} stroke={chart.axis} strokeDasharray="4 4" ifOverflow="extendDomain" />}
                <Bar dataKey="calories" fill={chart.energy} radius={[6, 6, 0, 0]} maxBarSize={36} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </ChartCard>

        <ChartCard title="Workouts per week" subtitle="Last 8 weeks" icon={Dumbbell} tone="train" isEmpty={workouts.total === 0} empty="Log a workout to start the chart.">
          <div className="h-56">
            <ResponsiveContainer>
              <BarChart data={weekData} margin={{ left: -24, right: 8 }}>
                <CartesianGrid stroke={chart.grid} vertical={false} />
                <XAxis dataKey="week" tick={chart.tick} tickLine={false} axisLine={false} />
                <YAxis allowDecimals={false} tick={chart.tick} tickLine={false} axisLine={false} />
                <Tooltip {...chart.tooltip} formatter={(v) => [v, 'Workouts']} labelFormatter={(l) => `Week of ${l}`} />
                <Bar dataKey="workouts" fill={chart.train} radius={[6, 6, 0, 0]} maxBarSize={36} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </ChartCard>

        <ChartCard title="Hydration" icon={Droplets} tone="water" subtitle={`Last 7 days · goal ${ml(hydration.goalMl)}`}
          isEmpty={waterData.every((d) => d.litres === 0)} empty="Add water to see your hydration trend.">
          <div className="h-56">
            <ResponsiveContainer>
              <BarChart data={waterData} margin={{ left: -16, right: 8 }}>
                <CartesianGrid stroke={chart.grid} vertical={false} />
                <XAxis dataKey="date" tick={chart.tick} tickLine={false} axisLine={false} />
                <YAxis tick={chart.tick} tickLine={false} axisLine={false} tickFormatter={(v) => `${num(v, 1)} L`} width={56} />
                <Tooltip {...chart.tooltip} formatter={(v) => [`${num(v, 2)} L`, 'Water']} />
                <ReferenceLine y={hydration.goalMl / 1000} stroke={chart.axis} strokeDasharray="4 4" ifOverflow="extendDomain" />
                <Bar dataKey="litres" fill={chart.water} radius={[6, 6, 0, 0]} maxBarSize={36} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </ChartCard>
      </div>

      <Card className="flex flex-wrap items-center justify-between gap-4 border-brand-400/30 bg-brand-400/5">
        <div className="flex items-center gap-3">
          <IconTile icon={Bot} tone="brand" size="md" />
          <div>
            <p className="font-medium">Ask your AI coach</p>
            <p className="text-sm text-ink-300">“How am I doing this week?” · “What should I train tomorrow?”</p>
          </div>
        </div>
        <Link to="/coach" className="inline-flex items-center gap-1 text-sm font-medium text-brand-400 hover:underline">Open coach <ArrowRight className="h-4 w-4" /></Link>
      </Card>
    </div>
  )
}
