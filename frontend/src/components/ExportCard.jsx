import { FileDown } from 'lucide-react'
import { useState } from 'react'
import { exportApi, userApi } from '../api/endpoints'
import { useAuth } from '../context/AuthContext'
import { Button, Card, CardTitle, ErrorMessage } from './ui'

/** "Download my data": saves a PDF of everything the user has logged. */
export default function ExportCard() {
  const { user, refreshUser } = useAuth()
  const [toggling, setToggling] = useState(false)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  const download = async () => {
    setLoading(true)
    setError('')
    try {
      const blob = await exportApi.pdf()
      // Make a temporary link to the file and click it, so the browser saves it.
      const url = URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url
      a.download = 'liftr-ai-my-data.pdf'
      document.body.appendChild(a)
      a.click()
      a.remove()
      setTimeout(() => URL.revokeObjectURL(url), 1000)
    } catch {
      setError('The PDF couldn’t be made just now. Try again in a minute.')
    } finally {
      setLoading(false)
    }
  }

  const toggleMonthly = async () => {
    setToggling(true)
    setError('')
    try {
      await userApi.setMonthlyExport(!user?.monthlyExport)
      await refreshUser()
    } catch {
      setError('That didn’t save. Try again.')
    } finally {
      setToggling(false)
    }
  }

  return (
    <Card accent="train" className="max-w-lg">
      <CardTitle icon={FileDown} tone="train" title="Download my data" subtitle="A PDF of everything you’ve logged" />
      <p className="text-sm text-ink-300">
        Your profile and targets, meals, workouts, plans, water, weight and measurements, and your AI coach chats, in one file.
      </p>
      <label className="mt-4 flex cursor-pointer items-center justify-between gap-3 rounded-xl border border-ink-700 bg-ink-800 px-3 py-2.5">
        <span className="text-sm">Email me a PDF on the last day of every month</span>
        <input type="checkbox" role="switch" className="peer sr-only" checked={Boolean(user?.monthlyExport)}
          disabled={toggling} onChange={toggleMonthly} />
        <span aria-hidden className="relative h-6 w-11 shrink-0 rounded-full bg-ink-600 transition-colors peer-checked:bg-brand-400 peer-focus-visible:outline-2 peer-focus-visible:outline-brand-400 after:absolute after:left-0.5 after:top-0.5 after:h-5 after:w-5 after:rounded-full after:bg-white after:shadow after:transition-transform peer-checked:after:translate-x-5" />
      </label>
      <ErrorMessage message={error} />
      <Button variant="secondary" className="mt-3" loading={loading} onClick={download}>
        <FileDown className="h-4 w-4" /> Download PDF
      </Button>
    </Card>
  )
}
