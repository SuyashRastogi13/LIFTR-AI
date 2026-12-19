import { FileDown } from 'lucide-react'
import { useState } from 'react'
import { exportApi } from '../api/endpoints'
import { Button, Card, CardTitle, ErrorMessage } from './ui'

/** "Download my data": saves a PDF of everything the user has logged. */
export default function ExportCard() {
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

  return (
    <Card accent="train" className="max-w-2xl">
      <CardTitle icon={FileDown} tone="train" title="Download my data" subtitle="A PDF of everything you’ve logged" />
      <p className="text-sm text-ink-300">
        Your profile and targets, meals, workouts, plans, water, weight and measurements, and your AI coach chats, in one file.
      </p>
      <ErrorMessage message={error} />
      <Button variant="secondary" className="mt-4" loading={loading} onClick={download}>
        <FileDown className="h-4 w-4" /> Download PDF
      </Button>
    </Card>
  )
}
