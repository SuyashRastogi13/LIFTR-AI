import { useEffect, useState } from 'react'

/*
 * "Install app" support. Chrome and Edge fire `beforeinstallprompt` once, early,
 * when the site can be installed. We keep that event so a button can show the
 * browser's install dialog later. Safari has no such event (install is
 * Share > Add to Home Screen), so the card explains that instead.
 */
let deferred = null
const listeners = new Set()

if (typeof window !== 'undefined') {
  window.addEventListener('beforeinstallprompt', (e) => {
    e.preventDefault() // stop the browser's own mini-banner; we show a button instead
    deferred = e
    listeners.forEach((fn) => fn())
  })
  window.addEventListener('appinstalled', () => {
    deferred = null
    listeners.forEach((fn) => fn())
  })
}

export const isInstalled = () =>
  window.matchMedia?.('(display-mode: standalone)').matches || window.navigator.standalone === true

export function useInstallPrompt() {
  const [canInstall, setCanInstall] = useState(Boolean(deferred))
  useEffect(() => {
    const update = () => setCanInstall(Boolean(deferred))
    listeners.add(update)
    return () => listeners.delete(update)
  }, [])

  const install = async () => {
    if (!deferred) return false
    deferred.prompt()
    const { outcome } = await deferred.userChoice
    deferred = null
    setCanInstall(false)
    return outcome === 'accepted'
  }
  return { canInstall, install }
}
