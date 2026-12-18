import { Check, Download, Puzzle, Smartphone } from 'lucide-react'
import { isInstalled, useInstallPrompt } from '../hooks/install'
import { Button, Card, CardTitle } from './ui'

/** Install LIFTR as an app (PWA) on this device. */
export function InstallCard() {
  const { canInstall, install } = useInstallPrompt()
  const installed = isInstalled()
  const ios = /iphone|ipad|ipod/i.test(navigator.userAgent)

  return (
    <Card accent="brand">
      <CardTitle icon={Smartphone} tone="brand" title="Install the app" subtitle="Open LIFTR from your home screen or dock, in its own window" />
      {installed ? (
        <p className="flex items-center gap-2 text-sm text-brand-400"><Check className="h-4 w-4" /> You’re using the installed app.</p>
      ) : canInstall ? (
        <Button onClick={install}><Download className="h-4 w-4" /> Install LIFTR</Button>
      ) : ios ? (
        <p className="text-sm text-ink-300">In Safari, tap the Share button, then <strong>Add to Home Screen</strong>.</p>
      ) : (
        <p className="text-sm text-ink-300">
          Look for the install icon at the right of your browser’s address bar, or open the browser menu and choose
          <strong> Install LIFTR AI</strong>. It appears on the live site (or localhost), not on other local addresses.
        </p>
      )}
    </Card>
  )
}

/** How to add the LIFTR browser extension (Chrome, Edge, Brave). */
export function ExtensionCard() {
  // The API lives at VITE_API_BASE_URL, or on this same site when that is empty (production).
  const apiAddress = (import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080') || window.location.origin
  return (
    <Card accent="weight">
      <CardTitle icon={Puzzle} tone="weight" title="Browser extension" subtitle="Log water or a quick meal and see today’s totals from your toolbar" />
      <ol className="list-decimal space-y-1.5 pl-5 text-sm text-ink-300">
        <li>Open <code className="rounded bg-ink-800 px-1.5 py-0.5 text-xs">chrome://extensions</code> and turn on <strong>Developer mode</strong>.</li>
        <li>Click <strong>Load unpacked</strong> and pick the <code className="rounded bg-ink-800 px-1.5 py-0.5 text-xs">extension</code> folder in the LIFTR project.</li>
        <li>Pin LIFTR, open it, and sign in with this account. In its settings, set the API address to <code className="rounded bg-ink-800 px-1.5 py-0.5 text-xs">{apiAddress}</code>.</li>
      </ol>
      <p className="mt-3 text-xs text-ink-400">It isn’t on the Chrome Web Store; it’s loaded from your copy of the project.</p>
    </Card>
  )
}
