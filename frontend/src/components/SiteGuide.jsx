import { Compass, Send, X } from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { answer, STARTERS } from '../utils/guide'

const HELLO = { from: 'guide', text: 'Hi! I’m the LIFTR guide. Tell me what you want to do, and I’ll show you where it is.' }

/**
 * The round help button in the bottom-right corner. It opens a small chat that
 * answers "where do I…?" questions about the site from a built-in list
 * (utils/guide.js). It runs fully in the browser: no AI model, no API key.
 */
export default function SiteGuide() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const [open, setOpen] = useState(false)
  const [text, setText] = useState('')
  const [messages, setMessages] = useState([HELLO])
  const listRef = useRef(null)
  const inputRef = useRef(null)

  useEffect(() => {
    if (open) {
      inputRef.current?.focus()
      listRef.current?.scrollTo({ top: listRef.current.scrollHeight })
    }
  }, [open, messages])

  // Escape closes the panel.
  useEffect(() => {
    if (!open) return undefined
    const onKey = (e) => { if (e.key === 'Escape') setOpen(false) }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [open])

  const ask = (q) => {
    const question = q.trim()
    if (!question) return
    const reply = answer(question, { isAdmin: user?.role === 'ADMIN' })
    setMessages((m) => [...m.slice(-20), { from: 'me', text: question }, { from: 'guide', ...reply }])
    setText('')
  }

  const go = (to) => {
    navigate(to)
    // On small screens the panel covers the page, so close it after jumping.
    if (window.innerWidth < 640) setOpen(false)
  }

  return (
    <div className="fixed bottom-4 right-4 z-40 flex flex-col items-end gap-3 sm:bottom-6 sm:right-6">
      {open && (
        <section role="dialog" aria-label="LIFTR guide"
          className="stack flex h-[min(520px,calc(100vh-6rem))] w-[min(360px,calc(100vw-2rem))] flex-col overflow-hidden rounded-2xl border border-ink-700 bg-ink-900">
          <header className="flex items-center gap-3 border-b border-ink-700 bg-brand-400/5 px-4 py-3">
            <span className="icon-3d flex h-9 w-9 items-center justify-center rounded-xl text-brand-400"><Compass className="h-5 w-5" /></span>
            <div className="mr-auto">
              <p className="font-display text-sm font-semibold">LIFTR guide</p>
              <p className="text-xs text-ink-400">Finds things on this site</p>
            </div>
            <button type="button" onClick={() => setOpen(false)} aria-label="Close guide"
              className="rounded-lg p-1.5 text-ink-300 hover:bg-ink-700"><X className="h-4 w-4" /></button>
          </header>

          <ol ref={listRef} className="flex-1 space-y-3 overflow-y-auto px-4 py-4" aria-live="polite">
            {messages.map((m, i) => (
              <li key={i} className={m.from === 'me' ? 'flex justify-end' : 'flex'}>
                <div className={m.from === 'me'
                  ? 'max-w-[85%] rounded-2xl rounded-br-md bg-brand-400 px-3 py-2 text-sm text-white dark:text-ink-950'
                  : 'max-w-[90%] rounded-2xl rounded-bl-md border border-ink-700 bg-ink-800 px-3 py-2 text-sm text-ink-100'}>
                  <p>{m.text}</p>
                  {m.to && (
                    <button type="button" onClick={() => go(m.to)}
                      className="mt-2 inline-flex h-8 items-center rounded-lg border border-brand-400/40 bg-ink-900 px-3 text-xs font-medium text-brand-400 hover:border-brand-400">
                      {m.label}
                    </button>
                  )}
                </div>
              </li>
            ))}
          </ol>

          {messages.length <= 1 && (
            <div className="flex flex-wrap gap-1.5 px-4 pb-3">
              {STARTERS.map((s) => (
                <button key={s} type="button" onClick={() => ask(s)}
                  className="rounded-full border border-ink-600 px-3 py-1 text-xs text-ink-200 hover:border-brand-400 hover:text-brand-400">{s}</button>
              ))}
            </div>
          )}

          <form onSubmit={(e) => { e.preventDefault(); ask(text) }} className="flex gap-2 border-t border-ink-700 p-3">
            <input ref={inputRef} value={text} onChange={(e) => setText(e.target.value)} maxLength={200}
              placeholder="Where do I…?" aria-label="Ask the guide"
              className="h-10 min-w-0 flex-1 rounded-xl border border-ink-600 bg-ink-800 px-3 text-sm placeholder:text-ink-400 focus:border-brand-400 focus:outline-none focus:ring-1 focus:ring-brand-400" />
            <button type="submit" disabled={!text.trim()} aria-label="Ask"
              className="flex h-10 w-10 items-center justify-center rounded-xl bg-brand-400 text-white disabled:opacity-50 dark:text-ink-950"><Send className="h-4 w-4" /></button>
          </form>
        </section>
      )}

      <button type="button" onClick={() => setOpen((o) => !o)} aria-expanded={open}
        aria-label={open ? 'Close guide' : 'Open the LIFTR guide'}
        className="flex h-14 w-14 items-center justify-center rounded-full bg-brand-400 text-white shadow-lg shadow-brand-500/30 ring-4 ring-brand-400/15 transition-transform hover:scale-105 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brand-400 dark:text-ink-950">
        {open ? <X className="h-6 w-6" /> : <Compass className="h-6 w-6" />}
      </button>
    </div>
  )
}
