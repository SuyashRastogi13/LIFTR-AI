import { Activity, BarChart3, Dumbbell, Flame, Plus, Trophy } from 'lucide-react'
import { useCallback, useEffect, useState } from 'react'
import { Bar, BarChart, CartesianGrid, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { errorMessage } from '../api/client'
import { workoutApi } from '../api/endpoints'
import ChartCard from '../components/ChartCard'
import { useChart } from '../components/chartTheme'
import DashboardCard from '../components/DashboardCard'
import WorkoutCard from '../components/WorkoutCard'
import WorkoutForm from '../components/WorkoutForm'
import { Button, Card, ConfirmationDialog, EmptyState, ErrorMessage, LoadingSpinner, Modal, PageHeader, Tabs } from '../components/ui'
import { longDate, num, shortDate, titleCase } from '../utils/format'

const PAGE_SIZE = 10

export default function Workouts() {
  const chart = useChart()
  const [tab, setTab] = useState('history')
  const [page, setPage] = useState(0)
  const [list, setList] = useState(null)
  const [stats, setStats] = useState(null)
  const [records, setRecords] = useState(null)
  const [error, setError] = useState('')
  const [editing, setEditing] = useState(undefined)
  const [toDelete, setToDelete] = useState(null)
  const [deleting, setDeleting] = useState(false)
  const [historyFor, setHistoryFor] = useState(null)
  const [exerciseHistory, setExerciseHistory] = useState(null)

  const load = useCallback(() => {
    setError('')
    workoutApi.list(page, PAGE_SIZE).then(setList).catch((e) => setError(errorMessage(e)))
    workoutApi.stats(12).then(setStats).catch(() => {})
    workoutApi.personalRecords().then(setRecords).catch(() => {})
  }, [page])

  useEffect(load, [load])

  useEffect(() => {
    if (!historyFor) return
    setExerciseHistory(null)
    workoutApi.exerciseHistory(historyFor.exerciseId).then(setExerciseHistory).catch(() => setExerciseHistory([]))
  }, [historyFor])

  const confirmDelete = async () => {
    setDeleting(true)
    try {
      await workoutApi.remove(toDelete.id)
      setToDelete(null)
      if (list.items.length === 1 && page > 0) setPage(page - 1)
      else load()
    } catch (e) {
      setError(errorMessage(e))
    } finally {
      setDeleting(false)
    }
  }

  const weekData = stats?.weeks.map((w) => ({ week: shortDate(w.weekStart), workouts: w.workouts, volume: Number(w.volumeKg) })) ?? []

  return (
    <div className="space-y-6">
      <PageHeader icon={Dumbbell} tone="train" title="Workouts" subtitle="Record what you lifted and watch the numbers climb."
        actions={<Button onClick={() => setEditing(null)}><Plus className="h-4 w-4" />Log workout</Button>} />
      <ErrorMessage message={error} onRetry={load} />

      {stats && (
        <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
          <DashboardCard icon={Dumbbell} tone="train" label="This week" value={stats.workoutsThisWeek} sub="workouts" />
          <DashboardCard icon={Flame} tone="energy" label="Streak" value={`${stats.streakWeeks} wk`} sub="weeks in a row with a workout" />
          <DashboardCard icon={Trophy} tone="weight" label="Personal records" value={records?.length ?? '–'} sub="exercises with a best lift" />
          <DashboardCard icon={Activity} tone="water" label="All time" value={stats.totalWorkouts} sub="workouts logged" />
        </div>
      )}

      <Tabs value={tab} onChange={setTab} options={[
        { value: 'history', label: 'History' }, { value: 'records', label: 'Personal records' }, { value: 'stats', label: 'Stats' }]} />

      {tab === 'history' && (!list ? <LoadingSpinner /> : list.totalItems === 0 ? (
        <EmptyState icon={Dumbbell} title="No workouts yet" text="Log your first session, or pick a plan and mark a day as done."
          action={<Button onClick={() => setEditing(null)}><Plus className="h-4 w-4" />Log workout</Button>} />
      ) : (
        <div className="space-y-3">
          {list.items.map((w) => <WorkoutCard key={w.id} summary={w} onEdit={setEditing} onDelete={setToDelete} />)}
          {list.totalPages > 1 && (
            <div className="flex items-center justify-between pt-2 text-sm">
              <Button variant="secondary" size="sm" disabled={page === 0} onClick={() => setPage(page - 1)}>Newer</Button>
              <span className="text-ink-400">Page {page + 1} of {list.totalPages}</span>
              <Button variant="secondary" size="sm" disabled={page + 1 >= list.totalPages} onClick={() => setPage(page + 1)}>Older</Button>
            </div>
          )}
        </div>
      ))}

      {tab === 'records' && (!records ? <LoadingSpinner /> : records.length === 0 ? (
        <EmptyState icon={Trophy} title="No records yet" text="Log a workout with weights and your best lift for each exercise shows up here." />
      ) : (
        <Card className="overflow-x-auto p-0">
          <table className="w-full text-sm">
            <thead className="text-left text-xs text-ink-400">
              <tr className="border-b border-ink-700"><th className="p-4 font-medium">Exercise</th><th className="p-4 font-medium">Muscle</th><th className="p-4 font-medium">Best</th><th className="p-4 font-medium">Date</th><th className="p-4" /></tr>
            </thead>
            <tbody>
              {records.map((r) => (
                <tr key={r.exerciseId} className="border-b border-ink-800 last:border-0">
                  <td className="p-4 font-medium">{r.exerciseName}</td>
                  <td className="p-4 text-ink-300">{titleCase(r.muscleGroup)}</td>
                  <td className="p-4"><span className="font-semibold text-brand-400">{num(r.weightKg, 1)} kg</span> <span className="text-ink-400">× {r.reps}</span></td>
                  <td className="p-4 text-ink-300">{shortDate(r.achievedOn)}</td>
                  <td className="p-4 text-right"><button className="text-xs text-brand-400 hover:underline" onClick={() => setHistoryFor(r)}>History</button></td>
                </tr>
              ))}
            </tbody>
          </table>
        </Card>
      ))}

      {tab === 'stats' && (
        <div className="grid gap-6 lg:grid-cols-2">
          <ChartCard title="Workouts per week" icon={BarChart3} tone="train" subtitle="Last 12 weeks" isEmpty={!stats || stats.totalWorkouts === 0} empty="Log workouts to see your consistency.">
            <div className="h-60"><ResponsiveContainer>
              <BarChart data={weekData} margin={{ left: -24, right: 8 }}>
                <CartesianGrid stroke={chart.grid} vertical={false} />
                <XAxis dataKey="week" tick={chart.tick} tickLine={false} axisLine={false} minTickGap={8} />
                <YAxis allowDecimals={false} tick={chart.tick} tickLine={false} axisLine={false} />
                <Tooltip {...chart.tooltip} labelFormatter={(l) => `Week of ${l}`} formatter={(v) => [v, 'Workouts']} />
                <Bar dataKey="workouts" fill={chart.train} radius={[6, 6, 0, 0]} maxBarSize={28} />
              </BarChart>
            </ResponsiveContainer></div>
          </ChartCard>
          <ChartCard title="Training volume" icon={Activity} tone="weight" subtitle="Sets × reps × kg per week" isEmpty={weekData.every((w) => w.volume === 0)} empty="Log weighted exercises to see volume.">
            <div className="h-60"><ResponsiveContainer>
              <LineChart data={weekData} margin={{ left: -4, right: 8 }}>
                <CartesianGrid stroke={chart.grid} vertical={false} />
                <XAxis dataKey="week" tick={chart.tick} tickLine={false} axisLine={false} minTickGap={8} />
                <YAxis tick={chart.tick} tickLine={false} axisLine={false} width={60} />
                <Tooltip {...chart.tooltip} labelFormatter={(l) => `Week of ${l}`} formatter={(v) => [`${num(v)} kg`, 'Volume']} />
                <Line type="monotone" dataKey="volume" stroke={chart.train} strokeWidth={2.5} dot={{ r: 3, fill: chart.train }} />
              </LineChart>
            </ResponsiveContainer></div>
          </ChartCard>
        </div>
      )}

      <Modal open={editing !== undefined} title={editing ? 'Edit workout' : 'Log workout'} onClose={() => setEditing(undefined)} wide>
        {editing !== undefined && <WorkoutForm key={editing?.id ?? 'new'} workout={editing} onSaved={() => { setEditing(undefined); setPage(0); load() }} />}
      </Modal>
      <ConfirmationDialog open={Boolean(toDelete)} title="Delete this workout?" loading={deleting}
        message={toDelete ? `“${toDelete.name}” on ${longDate(toDelete.workoutDate)} and its exercises will be deleted.` : ''}
        onConfirm={confirmDelete} onCancel={() => setToDelete(null)} />
      <Modal open={Boolean(historyFor)} title={historyFor?.exerciseName ?? ''} onClose={() => setHistoryFor(null)}>
        {!exerciseHistory ? <LoadingSpinner /> : (
          <ul className="space-y-2 text-sm">
            {exerciseHistory.map((h, i) => (
              <li key={i} className="flex justify-between rounded-xl bg-ink-800 px-3 py-2">
                <span>{shortDate(h.workoutDate)} · <span className="text-ink-300">{h.workoutName}</span></span>
                <span>{h.sets} × {h.reps}{h.weightKg != null ? ` @ ${num(h.weightKg, 1)} kg` : ''}</span>
              </li>
            ))}
          </ul>
        )}
      </Modal>
    </div>
  )
}
