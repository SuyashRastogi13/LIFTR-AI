import { Bot, History, Loader2, Plus, Send, Sparkles, Trash2 } from 'lucide-react'
import { useCallback, useEffect, useRef, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { errorMessage, fieldErrors } from '../api/client'
import { aiApi, userApi } from '../api/endpoints'
import ChatMessage from '../components/ChatMessage'
import PlanEditor from '../components/PlanEditor'
import { Button, Card, ConfirmationDialog, ErrorMessage, Field, IconTile, LoadingSpinner, PageHeader, Select, Tabs, Textarea } from '../components/ui'
import { isoDate, shortDate } from '../utils/format'

const MAX_CHARS = 1000
const SUGGESTIONS = [
  'How am I doing this week?',
  'What should I train tomorrow?',
  'Give me a high-protein vegetarian dinner idea',
  'Am I drinking enough water?',
]

/** Small banner saying whether the AI is set up, and how many requests are left this hour. */
function StatusLine({ status }) {
  if (!status) return null
  return status.configured ? (
    <p className="text-xs text-ink-400">AI connected · {status.requestsLeftThisHour} of {status.requestsPerHour} requests left this hour</p>
  ) : (
    <p className="rounded-xl border border-amber-400/30 bg-amber-400/10 px-3 py-2 text-xs text-amber-200">
      AI isn’t set up on this server yet (no API key). The coach will answer from your logs, and plan generation will offer a ready-made template.
    </p>
  )
}

/** Saved chats, newest first. Selecting one loads it; "New chat" starts fresh. */
function ChatList({ chats, activeId, onOpen, onNew, onDelete }) {
  return (
    <Card accent="brand" className="p-4">
      <div className="mb-3 flex items-center justify-between gap-2">
        <h2 className="flex items-center gap-2 font-display font-semibold"><History className="h-4 w-4 text-brand-400" aria-hidden />Your chats</h2>
        <Button size="sm" variant="secondary" onClick={onNew}><Plus className="h-4 w-4" />New</Button>
      </div>
      {chats === null ? <p className="text-sm text-ink-400">Loading…</p> : chats.length === 0 ? (
        <p className="text-sm text-ink-400">Your chats are saved here so you can come back to them.</p>
      ) : (
        <ul className="max-h-48 space-y-1 overflow-y-auto lg:max-h-[52vh]">
          {chats.map((c) => (
            <li key={c.id} className={`group flex items-center gap-1 rounded-xl ${c.id === activeId ? 'bg-brand-400/10' : 'hover:bg-ink-800'}`}>
              <button type="button" onClick={() => onOpen(c.id)} className="min-w-0 flex-1 px-3 py-2 text-left">
                <span className={`block truncate text-sm ${c.id === activeId ? 'font-medium text-brand-400' : 'text-ink-100'}`}>{c.title}</span>
                <span className="block text-[11px] text-ink-400">{shortDate(isoDate(new Date(c.updatedAt)))}</span>
              </button>
              <button type="button" onClick={() => onDelete(c)} aria-label={`Delete chat: ${c.title}`}
                className="mr-1 rounded-lg p-1.5 text-ink-400 opacity-60 hover:bg-red-500/15 hover:text-red-300 group-hover:opacity-100">
                <Trash2 className="h-3.5 w-3.5" />
              </button>
            </li>
          ))}
        </ul>
      )}
    </Card>
  )
}

function Chat({ onUsed }) {
  // Chats are saved on the server. conversationId is null until the first answer of a new chat.
  const [chats, setChats] = useState(null)
  const [conversationId, setConversationId] = useState(null)
  const [messages, setMessages] = useState([])
  const [text, setText] = useState('')
  const [sending, setSending] = useState(false)
  const [loadingChat, setLoadingChat] = useState(false)
  const [toDelete, setToDelete] = useState(null)
  const [error, setError] = useState('')
  const endRef = useRef(null)

  const loadChats = useCallback(() => aiApi.conversations().then(setChats).catch(() => setChats([])), [])
  useEffect(() => { loadChats() }, [loadChats])
  useEffect(() => { endRef.current?.scrollIntoView({ behavior: 'smooth', block: 'end' }) }, [messages, sending])

  const open = async (id) => {
    if (sending) return
    setError('')
    setLoadingChat(true)
    try {
      const c = await aiApi.conversation(id)
      setConversationId(c.id)
      setMessages(c.messages.map((m) => ({ role: m.role === 'USER' ? 'USER' : 'ASSISTANT', content: m.content, fallback: m.fallback })))
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setLoadingChat(false)
    }
  }

  const startNew = () => {
    if (sending) return
    setConversationId(null)
    setMessages([])
    setError('')
  }

  const confirmDelete = async () => {
    try {
      await aiApi.deleteConversation(toDelete.id)
      if (toDelete.id === conversationId) startNew()
      setToDelete(null)
      loadChats()
    } catch (err) {
      setError(errorMessage(err))
      setToDelete(null)
    }
  }

  const send = async (raw) => {
    const message = raw.trim()
    if (!message || sending) return
    if (message.length > MAX_CHARS) return setError(`Keep messages under ${MAX_CHARS} characters.`)
    setError('')
    setMessages((m) => [...m, { role: 'USER', content: message }])
    setText('')
    setSending(true)
    try {
      const res = await aiApi.chat(message, conversationId)
      setConversationId(res.conversationId)
      setMessages((m) => [...m, { role: 'ASSISTANT', content: res.reply, fallback: res.fallback }])
      loadChats()
    } catch (err) {
      // Put the text back so the user doesn't lose what they typed.
      setMessages((m) => m.slice(0, -1))
      setText(message)
      setError(err.code === 'ECONNABORTED' ? 'The coach took too long to answer. Try again.' : errorMessage(err))
    } finally {
      setSending(false)
      onUsed()
    }
  }

  const onKeyDown = (e) => {
    // Enter sends, Shift+Enter adds a new line.
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault()
      send(text)
    }
  }

  return (
    <div className="grid gap-5 lg:grid-cols-[260px_1fr]">
      <ChatList chats={chats} activeId={conversationId} onOpen={open} onNew={startNew} onDelete={setToDelete} />
      <Card className="flex min-h-[60vh] flex-col p-0">
        <div className="flex-1 space-y-4 overflow-y-auto p-4 sm:p-6">
          {loadingChat && <LoadingSpinner label="Opening chat…" />}
          {!loadingChat && messages.length === 0 && (
            <div className="py-8 text-center">
              <IconTile icon={Bot} tone="brand" size="lg" className="mx-auto mb-3" />
              <p className="font-display text-lg text-ink-100">Ask about your training, food or recovery</p>
              <p className="mt-1 text-sm text-ink-400">The coach reads your profile and the last 7 days of logs. It can’t change your data.</p>
              <div className="mx-auto mt-5 flex max-w-xl flex-wrap justify-center gap-2">
                {SUGGESTIONS.map((s) => (
                  <button key={s} type="button" onClick={() => send(s)}
                    className="rounded-full border border-ink-600 px-3 py-1.5 text-sm text-ink-200 hover:border-brand-400 hover:text-brand-400">{s}</button>
                ))}
              </div>
            </div>
          )}
          {!loadingChat && messages.map((m, i) => <ChatMessage key={i} {...m} />)}
          {sending && (
            <p className="flex items-center gap-2 pl-11 text-sm text-ink-400" role="status">
              <Loader2 className="h-4 w-4 animate-spin text-brand-400" aria-hidden /> Coach is thinking…
            </p>
          )}
          <div ref={endRef} />
        </div>
        <form className="border-t border-ink-700 p-3 sm:p-4" onSubmit={(e) => { e.preventDefault(); send(text) }}>
          <ErrorMessage message={error} />
          <div className="mt-2 flex items-end gap-2">
            <Textarea rows={2} value={text} onChange={(e) => setText(e.target.value)} onKeyDown={onKeyDown}
              placeholder="Ask your coach…" aria-label="Message" maxLength={MAX_CHARS} className="resize-none" />
            <Button type="submit" loading={sending} disabled={!text.trim()} aria-label="Send"><Send className="h-4 w-4" /></Button>
          </div>
          <div className="mt-2 flex items-center justify-between text-xs text-ink-400">
            <span>General guidance, not medical advice. Chats are saved to your account.</span>
            <span>{text.length}/{MAX_CHARS}</span>
          </div>
        </form>
      </Card>
      <ConfirmationDialog open={Boolean(toDelete)} title="Delete this chat?"
        message={toDelete ? `“${toDelete.title}” and all its messages will be deleted.` : ''}
        onConfirm={confirmDelete} onCancel={() => setToDelete(null)} />
    </div>
  )
}

const EQUIPMENT = [
  { value: 'BARBELL', label: 'Barbell' }, { value: 'DUMBBELL', label: 'Dumbbells' },
  { value: 'MACHINE', label: 'Machines' }, { value: 'CABLE', label: 'Cables' },
]

function PlanGenerator({ onUsed }) {
  const navigate = useNavigate()
  const [form, setForm] = useState({ daysPerWeek: '3', sessionMinutes: '45', equipment: EQUIPMENT.map((e) => e.value), focus: '' })
  const [draft, setDraft] = useState(null)
  const [error, setError] = useState('')
  const [errors, setErrors] = useState({})
  const [loading, setLoading] = useState(false)

  // Start from the number of training days in the user's profile.
  useEffect(() => {
    userApi.getProfile().then((p) => {
      if (p.workoutDays >= 2 && p.workoutDays <= 6) setForm((f) => ({ ...f, daysPerWeek: String(p.workoutDays) }))
    }).catch(() => {})
  }, [])

  const toggle = (value) => setForm((f) => ({
    ...f, equipment: f.equipment.includes(value) ? f.equipment.filter((v) => v !== value) : [...f.equipment, value],
  }))

  const generate = async (e) => {
    e.preventDefault()
    setError('')
    setErrors({})
    setLoading(true)
    try {
      setDraft(await aiApi.generatePlan({
        daysPerWeek: Number(form.daysPerWeek), sessionMinutes: Number(form.sessionMinutes),
        equipment: form.equipment, focus: form.focus.trim() || null,
      }))
    } catch (err) {
      setErrors(fieldErrors(err))
      setError(err.code === 'ECONNABORTED' ? 'Generating took too long. Try again.' : errorMessage(err))
    } finally {
      setLoading(false)
      onUsed()
    }
  }

  if (draft) {
    return (
      <Card>
        <div className={`mb-5 rounded-xl px-3 py-2 text-sm ${draft.fallback ? 'border border-amber-400/30 bg-amber-400/10 text-amber-200' : 'border border-brand-400/30 bg-brand-400/10 text-brand-300'}`}>
          {draft.note}
        </div>
        <PlanEditor plan={draft.plan} onSaved={() => navigate('/plans')} />
        <Button variant="ghost" className="mt-3 w-full" onClick={() => setDraft(null)}>Start over</Button>
      </Card>
    )
  }

  return (
    <Card>
      <form onSubmit={generate} className="space-y-5" noValidate>
        <ErrorMessage message={error} />
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Days per week" error={errors.daysPerWeek}>
            <Select value={form.daysPerWeek} onChange={(e) => { const v = e.target.value; setForm((f) => ({ ...f, daysPerWeek: v })) }}
              options={[2, 3, 4, 5, 6].map((n) => ({ value: String(n), label: `${n} days` }))} />
          </Field>
          <Field label="Time per session" error={errors.sessionMinutes}>
            <Select value={form.sessionMinutes} onChange={(e) => { const v = e.target.value; setForm((f) => ({ ...f, sessionMinutes: v })) }}
              options={[30, 45, 60, 75, 90].map((n) => ({ value: String(n), label: `${n} min` }))} />
          </Field>
        </div>
        <fieldset>
          <legend className="mb-1.5 text-sm font-medium text-ink-100">Equipment you can use</legend>
          <div className="flex flex-wrap gap-2">
            {EQUIPMENT.map((e) => (
              <label key={e.value} className={`cursor-pointer rounded-xl border px-3 py-1.5 text-sm ${form.equipment.includes(e.value) ? 'border-brand-400 bg-brand-400/10 text-brand-300' : 'border-ink-600 text-ink-300'}`}>
                <input type="checkbox" className="sr-only" checked={form.equipment.includes(e.value)} onChange={() => toggle(e.value)} />
                {e.label}
              </label>
            ))}
          </div>
          <p className="mt-1 text-xs text-ink-400">Bodyweight exercises are always included.</p>
        </fieldset>
        <Field label="Anything to focus on or avoid? (optional)" error={errors.focus} hint={`${form.focus.length}/300`}>
          <Textarea rows={2} maxLength={300} value={form.focus} placeholder="e.g. stronger legs, or my left knee hurts on lunges"
            onChange={(e) => { const v = e.target.value; setForm((f) => ({ ...f, focus: v })) }} />
        </Field>
        <Button type="submit" className="w-full" loading={loading}><Sparkles className="h-4 w-4" /> Generate plan</Button>
        <p className="text-center text-xs text-ink-400">You’ll get a draft to review and edit. Nothing is saved until you press Save.</p>
      </form>
    </Card>
  )
}

export default function Coach() {
  const [params, setParams] = useSearchParams()
  const tab = params.get('tab') === 'plan' ? 'plan' : 'chat'
  const [status, setStatus] = useState(null)

  const refreshStatus = () => aiApi.status().then(setStatus).catch(() => {})
  useEffect(() => { refreshStatus() }, [])

  return (
    <div className="space-y-5">
      <PageHeader icon={Bot} tone="brand" title="AI Coach" subtitle="Advice based on your own data, plus workout plans you can edit and save." />
      <div className="flex flex-wrap items-center justify-between gap-3">
        <Tabs value={tab} onChange={(t) => setParams(t === 'plan' ? { tab: 'plan' } : {})}
          options={[{ value: 'chat', label: 'Chat' }, { value: 'plan', label: 'Generate plan' }]} />
        <StatusLine status={status} />
      </div>
      {/* Both stay mounted so switching tabs doesn't lose the chat. */}
      <div hidden={tab !== 'chat'}><Chat onUsed={refreshStatus} /></div>
      <div hidden={tab !== 'plan'}><PlanGenerator onUsed={refreshStatus} /></div>
    </div>
  )
}
