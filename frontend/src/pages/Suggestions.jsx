import { Bug, Lightbulb, MessageSquare, Send } from 'lucide-react'
import { useCallback, useEffect, useState } from 'react'
import { errorMessage } from '../api/client'
import { suggestionApi } from '../api/endpoints'
import { Button, Card, CardTitle, ErrorMessage, Field, PageHeader, Textarea } from '../components/ui'
import { GuestNote } from '../components/Guest'
import { useAuth } from '../context/AuthContext'

const CATEGORIES = [
  { value: 'IDEA', label: 'Idea', icon: Lightbulb, tone: 'border-brand-400 text-brand-400 bg-brand-400/10' },
  { value: 'PROBLEM', label: 'Problem', icon: Bug, tone: 'border-energy text-energy bg-energy/10' },
  { value: 'OTHER', label: 'Other', icon: MessageSquare, tone: 'border-water text-water bg-water/10' },
]

/** Send an idea or report a problem. The team reads them on the Admin page. */
export default function Suggestions() {
  const { user } = useAuth()
  const [category, setCategory] = useState('IDEA')
  const [message, setMessage] = useState('')
  const [sending, setSending] = useState(false)
  const [error, setError] = useState('')
  const [sent, setSent] = useState(false)
  const [mine, setMine] = useState([])

  const load = useCallback(() => { suggestionApi.mine().then(setMine).catch(() => {}) }, [])
  useEffect(load, [load])

  const submit = async (e) => {
    e.preventDefault()
    setError('')
    setSent(false)
    if (message.trim().length < 5) return setError('Write a few words, at least 5 characters.')
    setSending(true)
    try {
      await suggestionApi.send(category, message.trim())
      setMessage('')
      setSent(true)
      load()
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setSending(false)
    }
  }

  return (
    <div className="space-y-6">
      <PageHeader icon={Lightbulb} tone="energy" title="Suggestions" subtitle="Tell us what would make LIFTR AI better, or what isn’t working." />
      <div className="grid gap-6 lg:grid-cols-[1.4fr_1fr] lg:items-start">
        <Card accent="energy">
          {user?.guest ? <GuestNote text="Guests can’t send suggestions, so we can reply to a real email. Save your account (it’s free) and send yours." /> : (
          <form onSubmit={submit} className="space-y-4" noValidate>
            <div className="flex flex-wrap gap-2" role="radiogroup" aria-label="Type">
              {CATEGORIES.map((c) => (
                <button key={c.value} type="button" role="radio" aria-checked={category === c.value} onClick={() => setCategory(c.value)}
                  className={`inline-flex items-center gap-1.5 rounded-full border px-3 py-1.5 text-sm transition-colors ${category === c.value ? c.tone : 'border-ink-600 text-ink-300 hover:border-ink-400'}`}>
                  <c.icon className="h-4 w-4" />{c.label}
                </button>
              ))}
            </div>
            <Field label="Your suggestion" hint={`${message.length}/2000`}>
              <Textarea rows={6} maxLength={2000} value={message} onChange={(e) => setMessage(e.target.value)}
                placeholder={category === 'PROBLEM' ? 'What happened, and on which page?' : 'What would you like to see?'} />
            </Field>
            <ErrorMessage message={error} />
            {sent && <p className="rounded-xl bg-brand-400/10 px-3 py-2 text-sm text-brand-400" role="status">Thanks! Your suggestion was sent.</p>}
            <Button type="submit" loading={sending}><Send className="h-4 w-4" />Send suggestion</Button>
            <p className="text-xs text-ink-400">The team sees your name and email with it, so they can reply.</p>
          </form>
          )}
        </Card>
        <Card>
          <CardTitle icon={MessageSquare} tone="water" title="You sent" subtitle="Your latest suggestions" />
          {mine.length === 0 ? <p className="text-sm text-ink-400">Nothing yet.</p> : (
            <ul className="space-y-2">
              {mine.map((s) => (
                <li key={s.id} className="rounded-xl bg-ink-800 px-3 py-2 text-sm">
                  <p className="text-xs text-ink-400">{CATEGORIES.find((c) => c.value === s.category)?.label} · {new Date(s.createdAt).toLocaleDateString(undefined, { day: 'numeric', month: 'short' })}</p>
                  <p className="mt-0.5 line-clamp-3 whitespace-pre-wrap">{s.message}</p>
                </li>
              ))}
            </ul>
          )}
        </Card>
      </div>
    </div>
  )
}
