import { CalendarRange, Check, Dumbbell, Pencil, Plus, Sparkles, Star, Trash2 } from 'lucide-react'
import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { errorMessage } from '../api/client'
import { planApi } from '../api/endpoints'
import PlanEditor from '../components/PlanEditor'
import RestTimer from '../components/RestTimer'
import WorkoutReminderCard from '../components/WorkoutReminderCard'
import { Button, Card, IconTile, ConfirmationDialog, EmptyState, ErrorMessage, LoadingSpinner, Modal, PageHeader } from '../components/ui'
import { isoDate, titleCase } from '../utils/format'

const SOURCE_LABEL = { TEMPLATE: 'Template', AI: 'AI generated', CUSTOM: 'Custom' }

function PlanDays({ plan, onComplete, completing }) {
  const today = new Date().toLocaleDateString('en-US', { weekday: 'long' }).toUpperCase()
  return (
    <div className="grid gap-3 md:grid-cols-2 xl:grid-cols-3">
      {plan.days.map((d) => (
        <div key={d.dayOfWeek} className={`rounded-xl border p-3 ${d.dayOfWeek === today ? 'border-brand-400/50 bg-brand-400/5' : 'border-ink-700 bg-ink-800/50'}`}>
          <div className="mb-2 flex items-center justify-between">
            <p className="text-sm font-semibold">{titleCase(d.dayOfWeek)}{d.dayOfWeek === today && <span className="ml-2 text-xs font-normal text-brand-400">today</span>}</p>
            {onComplete && (
              <Button size="sm" variant={d.dayOfWeek === today ? 'primary' : 'secondary'} loading={completing === d.dayOfWeek}
                onClick={() => onComplete(d.dayOfWeek)}><Check className="h-3.5 w-3.5" />Done</Button>
            )}
          </div>
          <ul className="space-y-1 text-sm">
            {d.exercises.map((e, i) => (
              <li key={i} className="flex justify-between gap-2">
                <span className="truncate">{e.exerciseName}</span>
                <span className="shrink-0 text-ink-400">{e.sets} × {e.reps}{e.targetWeightKg ? ` @ ${e.targetWeightKg} kg` : ''}</span>
              </li>
            ))}
          </ul>
        </div>
      ))}
    </div>
  )
}

const TEMPLATE_TONES = ['brand', 'train', 'energy']

export default function Plans() {
  const [plans, setPlans] = useState(null)
  const [templates, setTemplates] = useState([])
  const [selected, setSelected] = useState(null)
  const [editing, setEditing] = useState(undefined)
  const [toDelete, setToDelete] = useState(null)
  const [busy, setBusy] = useState(false)
  const [completing, setCompleting] = useState(null)
  const [notice, setNotice] = useState('')
  const [error, setError] = useState('')

  const load = useCallback(async (selectId) => {
    setError('')
    try {
      const list = await planApi.list()
      setPlans(list)
      const id = selectId ?? list.find((p) => p.active)?.id ?? list[0]?.id
      setSelected(id ? await planApi.get(id) : null)
    } catch (e) {
      setError(errorMessage(e))
    }
  }, [])

  useEffect(() => {
    load()
    planApi.templates().then(setTemplates).catch(() => {})
  }, [load])

  const complete = async (day) => {
    setCompleting(day)
    setNotice('')
    try {
      await planApi.complete(selected.id, day, isoDate())
      setNotice(`Logged ${titleCase(day)}’s workout for today. You can adjust weights in Workouts.`)
    } catch (e) {
      setError(errorMessage(e))
    } finally {
      setCompleting(null)
    }
  }

  const setActive = async () => {
    setBusy(true)
    try {
      const body = { ...toRequest(selected), active: true }
      await planApi.update(selected.id, body)
      await load(selected.id)
    } catch (e) {
      setError(errorMessage(e))
    } finally {
      setBusy(false)
    }
  }

  const confirmDelete = async () => {
    setBusy(true)
    try {
      await planApi.remove(toDelete.id)
      setToDelete(null)
      await load()
    } catch (e) {
      setError(errorMessage(e))
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="space-y-6">
      <PageHeader icon={CalendarRange} tone="train" title="Workout plans" subtitle="Your weekly routine. Start from a template, build your own, or let the AI draft one."
        actions={<>
          <Link to="/coach?tab=plan" className="inline-flex h-10 items-center gap-2 rounded-xl border border-ink-600 bg-ink-700 px-4 text-sm hover:bg-ink-600"><Sparkles className="h-4 w-4 text-brand-400" />Generate with AI</Link>
          <Button onClick={() => setEditing(null)}><Plus className="h-4 w-4" />New plan</Button>
        </>} />
      <ErrorMessage message={error} />
      {notice && <div className="rounded-xl border border-brand-400/30 bg-brand-400/10 p-3 text-sm text-brand-300" role="status">{notice} <Link to="/workouts" className="underline">Open Workouts</Link></div>}

      {!plans ? <LoadingSpinner /> : plans.length === 0 ? (
        <EmptyState icon={CalendarRange} title="No plan yet" text="Pick one of the templates below to get going in one click." />
      ) : (
        <div className="grid gap-6 lg:grid-cols-[280px_1fr]">
          <div className="space-y-2">
            {plans.map((p) => (
              <button key={p.id} onClick={() => planApi.get(p.id).then(setSelected)}
                className={`w-full rounded-xl border p-3 text-left transition-colors ${selected?.id === p.id ? 'border-brand-400/50 bg-ink-800' : 'border-ink-700 bg-ink-900 hover:bg-ink-800'}`}>
                <div className="flex items-center gap-2">
                  <span className="flex-1 truncate font-medium">{p.name}</span>
                  {p.active && <span className="rounded-full bg-brand-400 px-2 py-0.5 text-[11px] font-semibold text-ink-950">Active</span>}
                </div>
                <p className="mt-0.5 text-xs text-ink-400">{SOURCE_LABEL[p.source]} · {p.trainingDays} days · {p.exerciseCount} exercises</p>
              </button>
            ))}
          </div>
          {selected && (
            <Card accent="train">
              <div className="mb-4 flex flex-wrap items-start justify-between gap-3">
                <div>
                  <h2 className="font-display text-xl font-semibold">{selected.name}</h2>
                  {selected.description && <p className="mt-1 max-w-2xl text-sm text-ink-300">{selected.description}</p>}
                </div>
                <div className="flex flex-wrap gap-2">
                  {!selected.active && <Button size="sm" variant="secondary" loading={busy} onClick={setActive}><Star className="h-4 w-4" />Set active</Button>}
                  <Button size="sm" variant="secondary" onClick={() => setEditing(selected)}><Pencil className="h-4 w-4" />Edit</Button>
                  <Button size="sm" variant="danger" onClick={() => setToDelete(selected)}><Trash2 className="h-4 w-4" />Delete</Button>
                </div>
              </div>
              <p className="mb-3 text-xs text-ink-400">Press Done after training to log that day as today’s workout.</p>
              <PlanDays plan={selected} onComplete={complete} completing={completing} />
            </Card>
          )}
        </div>
      )}

      <div className="grid gap-6 md:grid-cols-2 md:items-start">
        <RestTimer />
        <WorkoutReminderCard />
      </div>

      <div>
        <h2 className="mb-3 font-display text-lg font-semibold">Templates</h2>
        <div className="grid gap-4 md:grid-cols-3">
          {templates.map((t, i) => (
            <Card key={t.name} accent={TEMPLATE_TONES[i % TEMPLATE_TONES.length]} className="flex flex-col">
              <div className="flex items-center gap-3">
                <IconTile icon={Dumbbell} tone={TEMPLATE_TONES[i % TEMPLATE_TONES.length]} size="sm" />
                <h3 className="font-semibold">{t.name}</h3>
              </div>
              <p className="mt-3 flex-1 text-sm text-ink-300">{t.description}</p>
              <p className="mt-3 text-xs text-ink-400">{t.days.map((d) => titleCase(d.dayOfWeek).slice(0, 3)).join(' · ')}</p>
              <Button size="sm" variant="secondary" className="mt-4" onClick={() => setEditing({ ...t, active: true })}>Use this template</Button>
            </Card>
          ))}
        </div>
        <p className="mt-3 text-xs text-ink-400">Plans are general guidance, not medical or rehabilitation advice. Adjust for injuries or limits, and stop if something hurts.</p>
      </div>

      <Modal open={editing !== undefined} title={editing?.id ? 'Edit plan' : 'New plan'} onClose={() => setEditing(undefined)} wide>
        {editing !== undefined && <PlanEditor key={editing?.id ?? editing?.name ?? 'new'} plan={editing}
          onSaved={(p) => { setEditing(undefined); load(p.id) }} />}
      </Modal>
      <ConfirmationDialog open={Boolean(toDelete)} title="Delete this plan?" loading={busy}
        message="The plan will be deleted. Workouts you already logged from it stay in your history."
        onConfirm={confirmDelete} onCancel={() => setToDelete(null)} />
    </div>
  )
}

function toRequest(plan) {
  return {
    name: plan.name, description: plan.description, source: plan.source, active: plan.active,
    days: plan.days.map((d) => ({ dayOfWeek: d.dayOfWeek, exercises: d.exercises.map((e) => ({
      exerciseId: e.exerciseId, sets: e.sets, reps: e.reps, targetWeightKg: e.targetWeightKg, restSeconds: e.restSeconds })) })),
  }
}
