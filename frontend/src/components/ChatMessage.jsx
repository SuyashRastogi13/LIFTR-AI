import { Bot, Database } from 'lucide-react'

/**
 * Renders "**bold**" inside a line as <strong>. Everything stays plain text:
 * React escapes it, so the AI's answer can never inject HTML into the page.
 */
function Inline({ text }) {
  const parts = text.split(/(\*\*[^*]+\*\*)/g)
  return parts.map((p, i) => (p.startsWith('**') && p.endsWith('**') && p.length > 4
    ? <strong key={i} className="font-semibold text-ink-100">{p.slice(2, -2)}</strong>
    : <span key={i}>{p}</span>))
}

/** Groups "- " / "* " lines into lists and the rest into paragraphs. */
function FormattedText({ text }) {
  const blocks = []
  for (const raw of text.split('\n')) {
    const line = raw.trim()
    if (!line) continue
    const bullet = line.match(/^[-*•]\s+(.*)$/)
    const last = blocks[blocks.length - 1]
    if (bullet) {
      if (last?.type === 'list') last.items.push(bullet[1])
      else blocks.push({ type: 'list', items: [bullet[1]] })
    } else {
      blocks.push({ type: 'p', text: line.replace(/^#+\s*/, '') })
    }
  }
  return (
    <div className="space-y-2">
      {blocks.map((b, i) => (b.type === 'list'
        ? <ul key={i} className="list-disc space-y-1 pl-5">{b.items.map((it, j) => <li key={j}><Inline text={it} /></li>)}</ul>
        : <p key={i}><Inline text={b.text} /></p>))}
    </div>
  )
}

/** One chat bubble. `fallback` marks answers built from the user's logs because the AI was unavailable. */
export default function ChatMessage({ role, content, fallback = false }) {
  if (role === 'USER') {
    return (
      <div className="flex justify-end">
        <div className="max-w-[85%] whitespace-pre-wrap rounded-2xl rounded-br-md bg-brand-400 px-4 py-2.5 text-sm text-ink-950">{content}</div>
      </div>
    )
  }
  return (
    <div className="flex gap-3">
      <span className="mt-0.5 grid h-8 w-8 shrink-0 place-items-center rounded-lg bg-ink-700 text-brand-400" aria-hidden><Bot className="h-4 w-4" /></span>
      <div className="max-w-[85%] rounded-2xl rounded-tl-md border border-ink-700 bg-ink-800 px-4 py-3 text-sm leading-relaxed text-ink-200">
        {fallback && (
          <span className="mb-2 inline-flex items-center gap-1 rounded-md bg-amber-400/10 px-2 py-0.5 text-xs text-amber-300">
            <Database className="h-3 w-3" aria-hidden /> From your logs
          </span>
        )}
        <FormattedText text={content} />
      </div>
    </div>
  )
}
