import { Check, Download, Smartphone } from 'lucide-react'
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
