import { MailCheck } from 'lucide-react'
import { useState } from 'react'
import { userApi } from '../api/endpoints'
import { useAuth } from '../context/AuthContext'
import { Button, IconTile } from './ui'

/**
 * Asks once whether the user wants a PDF of their data by email every month.
 * Shown until they answer; they can change it later in Settings, then Account.
 */
export default function MonthlyExportPrompt() {
  const { user, refreshUser } = useAuth()
  const [saving, setSaving] = useState(null)
  const [error, setError] = useState('')

  if (!user || user.monthlyExport != null) return null

  const answer = async (enabled) => {
    setSaving(enabled)
    setError('')
    try {
      await userApi.setMonthlyExport(enabled)
      await refreshUser()
    } catch {
      setError('That didn’t save. Try again.')
      setSaving(null)
    }
  }

  return (
    <section className="stack flex flex-wrap items-center gap-4 rounded-2xl border border-train/25 bg-train/5 p-4" aria-label="Monthly data email">
      <IconTile icon={MailCheck} tone="train" size="md" />
      <div className="mr-auto min-w-0 flex-1 basis-64">
        <p className="font-display font-semibold">Get your data by email every month?</p>
        <p className="text-sm text-ink-300">
          On the last day of each month, we’ll email {user.email} a PDF of that month’s meals, workouts, water and weight.
          You can turn it off any time in Settings.
        </p>
        {error && <p className="mt-1 text-sm text-red-300">{error}</p>}
      </div>
      <div className="flex gap-2">
        <Button variant="secondary" loading={saving === false} disabled={saving != null} onClick={() => answer(false)}>No thanks</Button>
        <Button loading={saving === true} disabled={saving != null} onClick={() => answer(true)}>Yes, email me</Button>
      </div>
    </section>
  )
}
