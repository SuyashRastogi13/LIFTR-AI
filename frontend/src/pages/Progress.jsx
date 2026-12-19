import { ClipboardList, Pencil, Plus, Ruler, Scale, Trash2, TrendingDown, TrendingUp } from 'lucide-react'
import { useCallback, useEffect, useState } from 'react'
import { CartesianGrid, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { errorMessage, fieldErrors } from '../api/client'
import { achievementsApi, progressApi } from '../api/endpoints'
import ChartCard from '../components/ChartCard'
import CompareCard from '../components/CompareCard'
import LevelCard from '../components/LevelCard'
import LiftChart from '../components/LiftChart'
import { useChart } from '../components/chartTheme'
import DashboardCard from '../components/DashboardCard'
import { Button, Card, ConfirmationDialog, EmptyState, ErrorMessage, Field, Input, LoadingSpinner, Modal, PageHeader, Tabs } from '../components/ui'
import { isoDate, kg, longDate, num, shortDate, signed } from '../utils/format'

const FIELDS = [
  ['weightKg', 'Weight (kg)', true], ['waistCm', 'Waist (cm)'], ['chestCm', 'Chest (cm)'],
  ['armCm', 'Arm (cm)'], ['hipCm', 'Hip (cm)'], ['bodyFatPct', 'Body fat % (estimate)'],
]

function ProgressForm({ entry, onSaved }) {
  const [form, setForm] = useState(() => {
    const f = { entryDate: entry?.entryDate ?? isoDate() }
    FIELDS.forEach(([k]) => { f[k] = entry?.[k] ?? '' })
    return f
  })
  const [errors, setErrors] = useState({})
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  const submit = async (e) => {
    e.preventDefault()
    setErrors({})
    setError('')
    const body = { entryDate: form.entryDate }
    FIELDS.forEach(([k]) => { body[k] = form[k] === '' ? null : Number(form[k]) })
    setSaving(true)
    try {
      onSaved(entry ? await progressApi.update(entry.id, body) : await progressApi.create(body))
    } catch (err) {
      setErrors(fieldErrors(err))
      setError(errorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  return (
    <form onSubmit={submit} className="space-y-4" noValidate>
      <ErrorMessage message={error} />
      <Field label="Date" error={errors.entryDate}><Input type="date" max={isoDate()} value={form.entryDate} onChange={(e) => { const v = e.target.value; setForm((f) => ({ ...f, entryDate: v })) }} /></Field>
      <div className="grid grid-cols-2 gap-3">
        {FIELDS.map(([k, label, required]) => (
          <Field key={k} label={required ? label : `${label}`} error={errors[k]} hint={required ? undefined : 'Optional'}>
            <Input type="number" inputMode="decimal" step="0.1" value={form[k]} onChange={(e) => { const v = e.target.value; setForm((f) => ({ ...f, [k]: v })) }} />
          </Field>
        ))}
      </div>
      <p className="text-xs text-ink-400">Weigh at the same time of day, e.g. in the morning before eating, for a fairer trend.</p>
      <Button type="submit" className="w-full" loading={saving}>{entry ? 'Save changes' : 'Add entry'}</Button>
    </form>
  )
}

export default function Progress() {
  const chart = useChart()
  const [range, setRange] = useState('MONTH')
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  const [editing, setEditing] = useState(undefined)
  const [toDelete, setToDelete] = useState(null)
  const [deleting, setDeleting] = useState(false)
  const [level, setLevel] = useState(null)

  useEffect(() => { achievementsApi.summary().then(setLevel).catch(() => setLevel(null)) }, [])

  const load = useCallback(() => {
    setError('')
    progressApi.history(range).then(setData).catch((e) => setError(errorMessage(e)))
  }, [range])

  useEffect(load, [load])

  const confirmDelete = async () => {
    setDeleting(true)
    try {
      await progressApi.remove(toDelete.id)
      setToDelete(null)
      load()
    } catch (e) {
      setError(errorMessage(e))
    } finally {
      setDeleting(false)
    }
  }

  const s = data?.summary
  const chartData = data?.entries.map((e) => ({
    date: shortDate(e.entryDate), weight: Number(e.weightKg), waist: e.waistCm != null ? Number(e.waistCm) : null,
  })) ?? []

  return (
    <div className="space-y-6">
      <PageHeader icon={TrendingUp} tone="weight" title="Progress" subtitle="Track weight and measurements to see the real trend."
        actions={<Button onClick={() => setEditing(null)}><Plus className="h-4 w-4" />Add entry</Button>} />
      {level && <LevelCard data={level} link />}
      <Tabs value={range} onChange={setRange} options={[
        { value: 'WEEK', label: 'Week' }, { value: 'MONTH', label: 'Month' }, { value: 'QUARTER', label: '3 months' }, { value: 'ALL', label: 'All' }]} />
      <ErrorMessage message={error} onRetry={load} />

      {!data ? <LoadingSpinner /> : data.entries.length === 0 ? (
        <EmptyState icon={Scale} title="No entries in this period" text="Add your weight today. A few entries a week is enough to see a trend."
          action={<Button onClick={() => setEditing(null)}><Plus className="h-4 w-4" />Add entry</Button>} />
      ) : (
        <>
          <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
            <DashboardCard icon={Scale} tone="weight" label="Latest weight" value={kg(s.latestWeightKg)} sub={longDate(s.latestDate)} />
            <DashboardCard icon={TrendingDown} tone="brand" label="Change" value={signed(s.weightChangeKg, 'kg')} sub={`since ${shortDate(s.firstDate)}`} />
            <DashboardCard icon={Ruler} tone="water" label="Waist change" value={s.waistChangeCm != null ? signed(s.waistChangeCm, 'cm') : '–'} sub="needs 2+ waist entries" />
            <DashboardCard icon={ClipboardList} tone="energy" label="Entries" value={s.entryCount} sub="in this period" />
          </div>
          <p className="text-xs text-ink-400">{s.note}</p>

          <div className="grid gap-6 lg:grid-cols-2">
            <ChartCard title="Weight" icon={Scale} tone="weight" isEmpty={chartData.length < 2} empty="Add one more entry to draw the line.">
              <div className="h-64"><ResponsiveContainer>
                <LineChart data={chartData} margin={{ left: -8, right: 8 }}>
                  <CartesianGrid stroke={chart.grid} vertical={false} />
                  <XAxis dataKey="date" tick={chart.tick} tickLine={false} axisLine={false} minTickGap={16} />
                  <YAxis tick={chart.tick} tickLine={false} axisLine={false} domain={['dataMin - 1', 'dataMax + 1']} unit=" kg" width={64} />
                  <Tooltip {...chart.tooltip} formatter={(v) => [kg(v), 'Weight']} />
                  <Line type="monotone" dataKey="weight" stroke={chart.weight} strokeWidth={2.5} dot={{ r: 3, fill: chart.weight }} />
                </LineChart>
              </ResponsiveContainer></div>
            </ChartCard>
            <ChartCard title="Waist" icon={Ruler} tone="water" isEmpty={chartData.filter((d) => d.waist != null).length < 2} empty="Add waist measurements on two or more days to see this chart.">
              <div className="h-64"><ResponsiveContainer>
                <LineChart data={chartData.filter((d) => d.waist != null)} margin={{ left: -8, right: 8 }}>
                  <CartesianGrid stroke={chart.grid} vertical={false} />
                  <XAxis dataKey="date" tick={chart.tick} tickLine={false} axisLine={false} minTickGap={16} />
                  <YAxis tick={chart.tick} tickLine={false} axisLine={false} domain={['dataMin - 1', 'dataMax + 1']} unit=" cm" width={64} />
                  <Tooltip {...chart.tooltip} formatter={(v) => [`${num(v, 1)} cm`, 'Waist']} />
                  <Line type="monotone" dataKey="waist" stroke={chart.sky} strokeWidth={2.5} dot={{ r: 3, fill: chart.sky }} />
                </LineChart>
              </ResponsiveContainer></div>
            </ChartCard>
          </div>

          <Card className="overflow-x-auto p-0">
            <table className="w-full text-sm">
              <thead className="text-left text-xs text-ink-400">
                <tr className="border-b border-ink-700">
                  <th className="p-4 font-medium">Date</th><th className="p-4 font-medium">Weight</th><th className="p-4 font-medium">Waist</th>
                  <th className="p-4 font-medium">Chest</th><th className="p-4 font-medium">Arm</th><th className="p-4 font-medium">Hip</th><th className="p-4 font-medium">Body fat</th><th className="p-4" />
                </tr>
              </thead>
              <tbody>
                {[...data.entries].reverse().map((e) => (
                  <tr key={e.id} className="border-b border-ink-800 last:border-0">
                    <td className="p-4">{shortDate(e.entryDate)}</td>
                    <td className="p-4 font-medium">{kg(e.weightKg)}</td>
                    {['waistCm', 'chestCm', 'armCm', 'hipCm'].map((k) => <td key={k} className="p-4 text-ink-300">{e[k] != null ? `${num(e[k], 1)} cm` : '–'}</td>)}
                    <td className="p-4 text-ink-300">{e.bodyFatPct != null ? `${num(e.bodyFatPct, 1)}%` : '–'}</td>
                    <td className="whitespace-nowrap p-4 text-right">
                      <button onClick={() => setEditing(e)} className="rounded-lg p-1.5 text-ink-300 hover:bg-ink-700" aria-label="Edit entry"><Pencil className="h-4 w-4" /></button>
                      <button onClick={() => setToDelete(e)} className="rounded-lg p-1.5 text-ink-300 hover:bg-red-500/15 hover:text-red-300" aria-label="Delete entry"><Trash2 className="h-4 w-4" /></button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </Card>
        </>
      )}

      <LiftChart />
      <CompareCard />

      <Modal open={editing !== undefined} title={editing ? 'Edit entry' : 'Add progress entry'} onClose={() => setEditing(undefined)}>
        {editing !== undefined && <ProgressForm key={editing?.id ?? 'new'} entry={editing} onSaved={() => { setEditing(undefined); load() }} />}
      </Modal>
      <ConfirmationDialog open={Boolean(toDelete)} title="Delete this entry?" loading={deleting}
        message={toDelete ? `Your entry for ${longDate(toDelete.entryDate)} will be deleted.` : ''}
        onConfirm={confirmDelete} onCancel={() => setToDelete(null)} />
    </div>
  )
}
