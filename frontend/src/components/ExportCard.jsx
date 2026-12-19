import { CalendarDays, FileDown, Mail } from 'lucide-react'
import { useState } from 'react'
import { exportApi, userApi } from '../api/endpoints'
import { useAuth } from '../context/AuthContext'
import { saveBlob, summaryFileName } from '../utils/download'
import { Button, Card, CardTitle, ErrorMessage } from './ui'

function Switch({ label, hint, checked, disabled, onChange }) {
  return (
    <label className={`flex cursor-pointer items-center justify-between gap-3 rounded-xl border border-ink-700 bg-ink-800 px-3 py-2.5 ${disabled ? 'opacity-60' : ''}`}>
      <span className="text-sm">{label}{hint && <span className="block text-xs text-ink-400">{hint}</span>}</span>
      <input type="checkbox" role="switch" className="peer sr-only" checked={checked} disabled={disabled} onChange={onChange} />
      <span aria-hidden className="relative h-6 w-11 shrink-0 rounded-full bg-ink-600 transition-colors peer-checked:bg-brand-400 peer-focus-visible:outline-2 peer-focus-visible:outline-brand-400 after:absolute after:left-0.5 after:top-0.5 after:h-5 after:w-5 after:rounded-full after:bg-white after:shadow after:transition-transform peer-checked:after:translate-x-5" />
    </label>
  )
}

/** Download a PDF (this month so far, or everything), and choose which emails to get. */
export default function ExportCard() {
  const { user, refreshUser } = useAuth()
  const [busy, setBusy] = useState('')
  const [error, setError] = useState('')
  const emailsOn = user?.emailUpdates !== false

  const download = async (kind) => {
    setBusy(kind)
    setError('')
    try {
      if (kind === 'month') saveBlob(await exportApi.monthPdf(), summaryFileName())
      else saveBlob(await exportApi.pdf(), 'liftr-ai-my-data.pdf')
    } catch {
      setError('The PDF couldn’t be made just now. Try again in a minute.')
    } finally {
      setBusy('')
    }
  }

  const save = async (kind, call) => {
    setBusy(kind)
    setError('')
    try {
      await call()
      await refreshUser()
    } catch {
      setError('That didn’t save. Try again.')
    } finally {
      setBusy('')
    }
  }

  return (
    <Card accent="train" className="max-w-lg">
      <CardTitle icon={FileDown} tone="train" title="Your data and emails" subtitle="Download a PDF any time, and choose what we email you" />
      <p className="text-sm text-ink-300">
        The PDF has your profile and targets, meals, workouts, plans, water, weight and measurements, and your AI coach chats.
      </p>
      <div className="mt-3 flex flex-wrap gap-2">
        <Button variant="secondary" loading={busy === 'month'} onClick={() => download('month')}>
          <CalendarDays className="h-4 w-4" /> This month so far
        </Button>
        <Button variant="secondary" loading={busy === 'all'} onClick={() => download('all')}>
          <FileDown className="h-4 w-4" /> Everything
        </Button>
      </div>

      {user?.guest ? (
        <p className="mt-5 rounded-xl border border-ink-700 bg-ink-800 px-3 py-2.5 text-sm text-ink-300">Guests don’t get emails. Save your account to turn on the monthly PDF email.</p>
      ) : <>
      <div className="mt-5 space-y-2">
        <Switch label="Email me a PDF on the last day of every month" checked={emailsOn && Boolean(user?.monthlyExport)}
          disabled={!emailsOn || busy === 'monthly'} hint={!emailsOn ? 'Turn emails on below to use this.' : undefined}
          onChange={() => save('monthly', () => userApi.setMonthlyExport(!user?.monthlyExport))} />
        <Switch label="Emails from LIFTR AI" hint="Turn off to stop all emails except password resets you ask for."
          checked={emailsOn} disabled={busy === 'emails'} onChange={() => save('emails', () => userApi.setEmailUpdates(!emailsOn))} />
      </div>
      <p className="mt-3 flex items-center gap-1.5 text-xs text-ink-400"><Mail className="h-3.5 w-3.5" aria-hidden /> Every email also has a one-click unsubscribe link.</p>
      </>}
      <ErrorMessage message={error} />
    </Card>
  )
}
