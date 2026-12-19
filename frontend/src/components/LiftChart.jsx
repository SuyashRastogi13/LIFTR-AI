import { Dumbbell } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { CartesianGrid, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { workoutApi } from '../api/endpoints'
import ChartCard from './ChartCard'
import { useChart } from './chartTheme'
import { Select } from './ui'
import { num, shortDate } from '../utils/format'

/**
 * Lift progress: the heaviest weight per session for one exercise.
 * The list only offers exercises that have a weighted lift logged.
 */
export default function LiftChart() {
  const chart = useChart()
  const [records, setRecords] = useState(null)
  const [exerciseId, setExerciseId] = useState('')
  const [points, setPoints] = useState(null)

  useEffect(() => {
    workoutApi.personalRecords().then((r) => {
      setRecords(r)
      if (r.length) setExerciseId(String(r[0].exerciseId))
    }).catch(() => setRecords([]))
  }, [])

  useEffect(() => {
    if (!exerciseId) return
    setPoints(null)
    workoutApi.exerciseHistory(exerciseId).then((history) => {
      const best = new Map()
      history.filter((h) => h.weightKg != null).forEach((h) => {
        best.set(h.workoutDate, Math.max(best.get(h.workoutDate) ?? 0, Number(h.weightKg)))
      })
      setPoints([...best.entries()].sort(([a], [b]) => a.localeCompare(b)).map(([d, w]) => ({ date: shortDate(d), weight: w })))
    }).catch(() => setPoints([]))
  }, [exerciseId])

  const picker = records?.length > 0 && (
    <Select aria-label="Exercise" className="h-9 w-48 text-sm" value={exerciseId} onChange={(e) => setExerciseId(e.target.value)}
      options={records.map((r) => ({ value: String(r.exerciseId), label: r.exerciseName }))} />
  )
  const first = points?.[0]?.weight
  const last = points?.[points.length - 1]?.weight

  return (
    <ChartCard title="Lift progress" icon={Dumbbell} tone="train" action={picker}
      subtitle={points?.length > 1 ? `Heaviest set each session · ${last - first >= 0 ? '+' : ''}${num(last - first, 1)} kg since ${points[0].date}` : 'Heaviest set each session'}
      isEmpty={!records || records.length === 0 || !points || points.length < 2}
      empty={records?.length === 0
        ? <p>Log a workout with weights to see your lifts here. <Link to="/workouts" className="text-brand-400 hover:underline">Open Workouts</Link></p>
        : 'Log this exercise in one more session to draw the line.'}>
      <div className="h-64"><ResponsiveContainer>
        <LineChart data={points ?? []} margin={{ left: -8, right: 8 }}>
          <CartesianGrid stroke={chart.grid} vertical={false} />
          <XAxis dataKey="date" tick={chart.tick} tickLine={false} axisLine={false} minTickGap={16} />
          <YAxis tick={chart.tick} tickLine={false} axisLine={false} domain={['dataMin - 5', 'dataMax + 5']} unit=" kg" width={64} />
          <Tooltip {...chart.tooltip} formatter={(v) => [`${num(v, 1)} kg`, 'Heaviest set']} />
          <Line type="monotone" dataKey="weight" stroke={chart.train} strokeWidth={2.5} dot={{ r: 3, fill: chart.train }} />
        </LineChart>
      </ResponsiveContainer></div>
    </ChartCard>
  )
}
