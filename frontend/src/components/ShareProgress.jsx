import { Check, Copy, Download, Link2, Share2, Trash2 } from 'lucide-react'
import { useCallback, useEffect, useState } from 'react'
import api, { errorMessage } from '../api/client'
import { shareApi } from '../api/endpoints'
import { saveBlob } from '../utils/download'
import { Button, ErrorMessage, Modal } from './ui'

const imageOf = (slug) => `${api.defaults.baseURL ?? ''}/api/public/shares/${slug}/image.png`

// Each app's own "share a link" address. Instagram and Discord have none, so
// they get "download the picture" and "copy the link" instead.
const APPS = [
  { name: 'WhatsApp', color: 'bg-[#25D366]', href: (u, t) => `https://wa.me/?text=${encodeURIComponent(`${t} ${u}`)}` },
  { name: 'Telegram', color: 'bg-[#229ED9]', href: (u, t) => `https://t.me/share/url?url=${encodeURIComponent(u)}&text=${encodeURIComponent(t)}` },
  { name: 'Reddit', color: 'bg-[#FF4500]', href: (u, t) => `https://www.reddit.com/submit?url=${encodeURIComponent(u)}&title=${encodeURIComponent(t)}` },
  { name: 'X', color: 'bg-black', href: (u, t) => `https://x.com/intent/post?text=${encodeURIComponent(t)}&url=${encodeURIComponent(u)}` },
  { name: 'Facebook', color: 'bg-[#1877F2]', href: (u) => `https://www.facebook.com/sharer/sharer.php?u=${encodeURIComponent(u)}` },
  { name: 'LinkedIn', color: 'bg-[#0A66C2]', href: (u) => `https://www.linkedin.com/sharing/share-offsite/?url=${encodeURIComponent(u)}` },
]

function ShareDialog({ open, onClose }) {
  const [showName, setShowName] = useState(true)
  const [share, setShare] = useState(null)
  const [links, setLinks] = useState([])
  const [busy, setBusy] = useState('')
  const [copied, setCopied] = useState(false)
  const [error, setError] = useState('')

  const loadLinks = useCallback(() => shareApi.mine().then(setLinks).catch(() => {}), [])
  useEffect(() => { if (open) loadLinks() }, [open, loadLinks])

  const text = share ? `I'm Level ${share.level} (${share.levelTitle}) with ${share.xp} XP on LIFTR AI 💪` : ''

  const create = async () => {
    setBusy('create'); setError('')
    try {
      setShare(await shareApi.create(showName))
      loadLinks()
    } catch (e) {
      setError(errorMessage(e))
    } finally {
      setBusy('')
    }
  }

  const copy = async () => {
    try {
      await navigator.clipboard.writeText(share.url)
      setCopied(true)
      setTimeout(() => setCopied(false), 2000)
    } catch {
      setError('Copying was blocked by the browser. Select the link and copy it.')
    }
  }

  const imageBlob = async () => {
    const res = await fetch(imageOf(share.slug))
    if (!res.ok) throw new Error('Could not load the picture')
    return res.blob()
  }

  const download = async () => {
    setBusy('download'); setError('')
    try { saveBlob(await imageBlob(), 'liftr-ai-progress.png') } catch (e) { setError(e.message) } finally { setBusy('') }
  }

  // Phones: the system share sheet, with the picture, reaches Instagram and every other app.
  const canShareFiles = typeof navigator !== 'undefined' && typeof navigator.canShare === 'function'
  const nativeShare = async () => {
    setError('')
    try {
      const file = new File([await imageBlob()], 'liftr-ai-progress.png', { type: 'image/png' })
      const data = navigator.canShare({ files: [file] }) ? { files: [file], text: `${text} ${share.url}` } : { text, url: share.url }
      await navigator.share(data)
    } catch (e) {
      if (e?.name !== 'AbortError') setError('Sharing didn’t open. Use the buttons below instead.')
    }
  }

  const remove = async (id) => {
    await shareApi.remove(id).catch((e) => setError(errorMessage(e)))
    if (share?.id === id) setShare(null)
    loadLinks()
  }

  const close = () => { setShare(null); setError(''); onClose() }

  return (
    <Modal open={open} title="Share my progress" onClose={close} wide>
      {!share ? (
        <div className="space-y-4">
          <p className="text-sm text-ink-300">
            Makes a picture of your level, XP, streak, workouts and badges, with a link anyone can open. Your email,
            weight and logs are never shown.
          </p>
          <label className="flex cursor-pointer items-center gap-3 rounded-xl border border-ink-700 bg-ink-800 px-3 py-2.5 text-sm">
            <input type="checkbox" className="h-4 w-4 accent-brand-400" checked={showName} onChange={(e) => setShowName(e.target.checked)} />
            Show my first name on the card
          </label>
          <ErrorMessage message={error} />
          <Button onClick={create} loading={busy === 'create'}><Share2 className="h-4 w-4" />Make my card</Button>
        </div>
      ) : (
        <div className="space-y-4">
          <img src={imageOf(share.slug)} alt={`Progress card: Level ${share.level}, ${share.xp} XP`}
            className="aspect-[1200/630] w-full rounded-xl border border-ink-700 bg-ink-800" />
          <div className="flex gap-2">
            <input readOnly value={share.url} aria-label="Share link" onFocus={(e) => e.target.select()}
              className="min-w-0 flex-1 rounded-xl border border-ink-700 bg-ink-800 px-3 py-2 text-sm" />
            <Button variant="secondary" onClick={copy}>{copied ? <Check className="h-4 w-4" /> : <Copy className="h-4 w-4" />}{copied ? 'Copied' : 'Copy link'}</Button>
          </div>
          {canShareFiles && (
            <Button className="w-full sm:hidden" onClick={nativeShare}><Share2 className="h-4 w-4" />Share to Instagram, WhatsApp…</Button>
          )}
          <div className="flex flex-wrap gap-2">
            {APPS.map((a) => (
              <a key={a.name} href={a.href(share.url, text)} target="_blank" rel="noopener noreferrer"
                className="inline-flex items-center gap-2 rounded-xl border border-ink-700 bg-ink-900 px-3 py-1.5 text-sm font-medium hover:bg-ink-800">
                <span className={`h-2.5 w-2.5 rounded-full ${a.color}`} aria-hidden />{a.name}
              </a>
            ))}
          </div>
          <div className="grid gap-2 sm:grid-cols-2">
            <div className="rounded-xl border border-ink-700 bg-ink-800 p-3 text-sm">
              <p className="font-medium">Instagram</p>
              <p className="mb-2 text-xs text-ink-400">Save the picture, then post it to your story or feed.</p>
              <Button size="sm" variant="secondary" onClick={download} loading={busy === 'download'}><Download className="h-4 w-4" />Download picture</Button>
            </div>
            <div className="rounded-xl border border-ink-700 bg-ink-800 p-3 text-sm">
              <p className="font-medium">Discord and others</p>
              <p className="mb-2 text-xs text-ink-400">Paste the link in any chat. The card shows up as the preview.</p>
              <Button size="sm" variant="secondary" onClick={copy}><Link2 className="h-4 w-4" />Copy link</Button>
            </div>
          </div>
          <ErrorMessage message={error} />
        </div>
      )}

      {links.length > 0 && (
        <details className="mt-5 border-t border-ink-700 pt-4 text-sm">
          <summary className="cursor-pointer font-medium text-ink-200">Your share links ({links.length})</summary>
          <p className="mt-1 text-xs text-ink-400">Each link shows your numbers from the day you made it. Delete one and it stops working.</p>
          <ul className="mt-2 divide-y divide-ink-700">
            {links.map((l) => (
              <li key={l.id} className="flex items-center gap-3 py-2">
                <a href={l.url} target="_blank" rel="noopener noreferrer" className="min-w-0 flex-1 truncate text-brand-400 hover:underline">{l.url}</a>
                <span className="shrink-0 text-xs text-ink-400">Level {l.level} · {l.views} {l.views === 1 ? 'view' : 'views'} · {new Date(l.createdAt).toLocaleDateString(undefined, { day: 'numeric', month: 'short' })}</span>
                <button onClick={() => remove(l.id)} className="rounded-lg p-1.5 text-ink-400 hover:bg-red-500/15 hover:text-red-300" aria-label="Delete share link"><Trash2 className="h-4 w-4" /></button>
              </li>
            ))}
          </ul>
        </details>
      )}
    </Modal>
  )
}

/** A "Share" button that opens the share dialog. */
export default function ShareProgressButton({ className = '', size = 'sm' }) {
  const [open, setOpen] = useState(false)
  return (
    <>
      <Button variant="secondary" size={size} className={className} onClick={() => setOpen(true)}><Share2 className="h-4 w-4" />Share progress</Button>
      <ShareDialog open={open} onClose={() => setOpen(false)} />
    </>
  )
}
