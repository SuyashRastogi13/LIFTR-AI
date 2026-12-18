import { Activity, ArrowRight, Beef, Bot, Droplets, Dumbbell, Flame, Plus, Scale, Utensils } from 'lucide-react'
import { useCallback, useEffect, useState } from 'react'
import { Link, useLocation } from 'react-router-dom'
import { Bar, BarChart, CartesianGrid, Cell, Line, LineChart, Pie, PieChart, ReferenceLine, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { errorMessage } from '../api/client'
import { dashboardApi } from '../api/endpoints'
import ChartCard from '../components/ChartCard'
import { useChart } from '../components/chartTheme'
import DashboardCard from '../components/DashboardCard'
import { Card, EmptyState, ErrorMessage, LoadingSpinner, PageHeader, ProgressBar } from '../components/ui'
import { grams, kcal, kg, longDate, ml, num, shortDate, signed, time, titleCase } from '../utils/format'

const ACTIVITY_ICONS = { FOOD: Utensils, WATER: Droplets, WORKOUT: Dumbbell }

export default function Dashboard() {
  const chart = useChart()
  const location = useLocation()
  const [data, setData] = useState(null)
  const [error, setError] = useState('')

  const load = useCallback(() => {
    setError('')
    dashboardApi.summary().then(setData).catch((e) => setError(errorMessage(e)))
  }, [])

  useEffect(load, [load])

  if (error) return <ErrorMessage message={error} onRetry={load} />
  if (!data) return <LoadingSpinner />

  const { nutrition, hydration, workouts, weight } = data
  const t = nutrition.targets
  const firstName = data.fullName.split(' ')[0]

  const macroData = [
    { name: 'Protein', value: Number(nutrition.totals.proteinG) * 4, grams: nutrition.totals.proteinG, color: chart.brand },
    { name: 'Carbs', value: Number(nutrition.totals.carbsG) * 4, grams: nutrition.totals.carbsG, color: chart.sky },
    { name: 'Fat', value: Number(nutrition.totals.fatG) * 9, grams: nutrition.totals.fatG, color: chart.amber },
  ]
  const caloriesData = data.caloriesLast7Days.map((d) => ({ date: shortDate(d.date), calories: Number(d.totals.calories) }))
  const waterData = data.hydrationLast7Days.map((d) => ({ date: shortDate(d.date), litres: d.totalMl / 1000 }))
  const weekData = workouts.last8Weeks.map((w) => ({ week: shortDate(w.weekStart), workouts: w.workouts }))
  const weightData = weight.last90Days.map((p) => ({ date: shortDate(p.date), weight: Number(p.weightKg) }))

  return (
    <div className="space-y-6">
      <PageHeader
        title={location.state?.welcome ? `Welcome, ${firstName}` : `Hi, ${firstName}`}
        subtitle={`${longDate(data.date)}${data.goal ? ` · Goal: ${titleCase(data.goal)}` : ''}`}
        actions={<>
          <Link to="/nutrition" className="inline-flex h-10 items-center gap-2 rounded-xl bg-brand-400 px-4 text-sm font-medium text-ink-950 hover:bg-brand-300"><Plus className="h-4 w-4" />Log food</Link>
          <Link to="/workouts" className="inline-flex h-10 items-center gap-2 rounded-xl border border-ink-600 bg-ink-700 px-4 text-sm hover:bg-ink-600"><Dumbbell className="h-4 w-4" />Log workout</Link>
        </>}
      />

      {/* Summary cards */}
      <div className="grid grid-cols-2 gap-3 lg:grid-cols-5">
        <DashboardCard icon={Scale} label="Current weight" value={weight.currentKg ? kg(weight.currentKg) : '–'}
          sub={weight.changeLast30DaysKg != null ? `${signed(weight.changeLast30DaysKg, 'kg')} in 30 days` : 'Log weight in Progress'} />
        <DashboardCard icon={Flame} label="Calories today" value={num(nutrition.totals.calories)}
          sub={t ? `of ${num(t.calories)} kcal target` : 'No target yet'}>
          {t && <ProgressBar value={Number(nutrition.totals.calories)} max={Number(t.calories)} label="Calories" />}
        </DashboardCard>
        <DashboardCard icon={Beef} label="Protein today" value={grams(nutrition.totals.proteinG)}
          sub={t ? `of ${grams(t.proteinG)}` : ''}>
          {t && <ProgressBar value={Number(nutrition.totals.proteinG)} max={Number(t.proteinG)} label="Protein" />}
        </DashboardCard>
        <DashboardCard icon={Droplets} label="Water today" value={ml(hydration.totalMl)} sub={`of ${ml(hydration.goalMl)}`}>
          <ProgressBar value={hydration.totalMl} max={hydration.goalMl} color="bg-sky-400" label="Water" />
        </DashboardCard>
        <DashboardCard icon={Dumbbell} label="Workouts this week" value={workouts.thisWeek} accent={workouts.streakWeeks > 1}
          sub={workouts.streakWeeks > 0 ? `${workouts.streakWeeks}-week streak` : 'Start a streak this week'} className="col-span-2 lg:col-span-1" />
      </div>

      <div className="grid gap-6 lg:grid-cols-3">
        {/* Today's workout */}
        <Card className="lg:col-span-1">
          <div className="mb-3 flex items-center justify-between">
            <h2 className="font-display font-semibold">Today’s workout</h2>
            <Link to="/plans" className="text-xs text-brand-400 hover:underline">Plans</Link>
          </div>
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
        <Card>
          <div className="mb-3 flex items-center justify-between">
            <h2 className="font-display font-semibold">Today’s nutrition</h2>
            <Link to="/nutrition" className="text-xs text-brand-400 hover:underline">Open log</Link>
          </div>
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
                      {target && <ProgressBar value={Number(m.grams)} max={Number(target)} label={m.name} />}
                    </li>
                  )
                })}
              </ul>
            </div>
          )}
        </Card>

        {/* Recent activity */}
        <Card>
          <h2 className="mb-3 font-display font-semibold">Recent activity</h2>
          {data.recentActivity.length === 0 ? (
            <EmptyState icon={Activity} title="Nothing yet" text="Your meals, water and workouts will show up here." />
          ) : (
            <ul className="space-y-3">
              {data.recentActivity.map((a, i) => {
                const Icon = ACTIVITY_ICONS[a.type] ?? Activity
                return (
                  <li key={i} className="flex items-center gap-3 text-sm">
                    <span className="grid h-8 w-8 shrink-0 place-items-center rounded-lg bg-ink-800 text-brand-400"><Icon className="h-4 w-4" /></span>
                    <span className="min-w-0 flex-1 truncate">{a.title}</span>
                    <span className="shrink-0 text-xs text-ink-400">{a.type === 'WORKOUT' ? 'workout' : time(a.at)}</span>
                  </li>
                )
              })}
            </ul>
          )}
        </Card>
      </div>

      {/* Charts */}
      <div className="grid gap-6 lg:grid-cols-2">
        <ChartCard title="Weight" subtitle="Last 90 days" isEmpty={weightData.length < 2}
          empty={<span>Log your weight on at least two days to see a trend.<br /><Link to="/progress" className="text-brand-400 hover:underline">Go to Progress</Link></span>}>
          <div className="h-56">
            <ResponsiveContainer>
              <LineChart data={weightData} margin={{ left: -12, right: 8 }}>
                <CartesianGrid stroke={chart.grid} vertical={false} />
                <XAxis dataKey="date" tick={chart.tick} tickLine={false} axisLine={false} minTickGap={24} />
                <YAxis tick={chart.tick} tickLine={false} axisLine={false} domain={['dataMin - 1', 'dataMax + 1']} unit=" kg" width={64} />
                <Tooltip {...chart.tooltip} formatter={(v) => [kg(v), 'Weight']} />
                <Line type="monotone" dataKey="weight" stroke={chart.brand} strokeWidth={2.5} dot={{ r: 3, fill: chart.brand }} />
              </LineChart>
            </ResponsiveContainer>
          </div>
        </ChartCard>

        <ChartCard title="Calories" subtitle={t ? `Last 7 days · target ${num(t.calories)} kcal` : 'Last 7 days'}
          isEmpty={caloriesData.every((d) => d.calories === 0)} empty="Log meals to see your daily calories.">
          <div className="h-56">
            <ResponsiveContainer>
              <BarChart data={caloriesData} margin={{ left: -12, right: 8 }}>
                <CartesianGrid stroke={chart.grid} vertical={false} />
                <XAxis dataKey="date" tick={chart.tick} tickLine={false} axisLine={false} />
                <YAxis tick={chart.tick} tickLine={false} axisLine={false} width={56} />
                <Tooltip {...chart.tooltip} formatter={(v) => [kcal(v), 'Calories']} />
                {t && <ReferenceLine y={Number(t.calories)} stroke={chart.axis} strokeDasharray="4 4" ifOverflow="extendDomain" />}
                <Bar dataKey="calories" fill={chart.brand} radius={[6, 6, 0, 0]} maxBarSize={36} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </ChartCard>

        <ChartCard title="Workouts per week" subtitle="Last 8 weeks" isEmpty={workouts.total === 0} empty="Log a workout to start the chart.">
          <div className="h-56">
            <ResponsiveContainer>
              <BarChart data={weekData} margin={{ left: -24, right: 8 }}>
                <CartesianGrid stroke={chart.grid} vertical={false} />
                <XAxis dataKey="week" tick={chart.tick} tickLine={false} axisLine={false} />
                <YAxis allowDecimals={false} tick={chart.tick} tickLine={false} axisLine={false} />
                <Tooltip {...chart.tooltip} formatter={(v) => [v, 'Workouts']} labelFormatter={(l) => `Week of ${l}`} />
                <Bar dataKey="workouts" fill={chart.brand} radius={[6, 6, 0, 0]} maxBarSize={36} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </ChartCard>

        <ChartCard title="Hydration" subtitle={`Last 7 days · goal ${ml(hydration.goalMl)}`}
          isEmpty={waterData.every((d) => d.litres === 0)} empty="Add water to see your hydration trend.">
          <div className="h-56">
            <ResponsiveContainer>
              <BarChart data={waterData} margin={{ left: -16, right: 8 }}>
                <CartesianGrid stroke={chart.grid} vertical={false} />
                <XAxis dataKey="date" tick={chart.tick} tickLine={false} axisLine={false} />
                <YAxis tick={chart.tick} tickLine={false} axisLine={false} tickFormatter={(v) => `${num(v, 1)} L`} width={56} />
                <Tooltip {...chart.tooltip} formatter={(v) => [`${num(v, 2)} L`, 'Water']} />
                <ReferenceLine y={hydration.goalMl / 1000} stroke={chart.axis} strokeDasharray="4 4" ifOverflow="extendDomain" />
                <Bar dataKey="litres" fill={chart.sky} radius={[6, 6, 0, 0]} maxBarSize={36} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </ChartCard>
      </div>

      <Card className="flex flex-wrap items-center justify-between gap-4 border-brand-400/30 bg-brand-400/5">
        <div className="flex items-center gap-3">
          <span className="grid h-10 w-10 place-items-center rounded-xl bg-brand-400 text-ink-950"><Bot className="h-5 w-5" /></span>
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
