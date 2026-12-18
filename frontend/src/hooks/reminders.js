import { useEffect } from 'react'
import { hydrationApi } from '../api/endpoints'
import { ml } from '../utils/format'

/*
 * Water reminders, done in the browser with the Notification API.
 * Settings live in localStorage (they're per device, like notification
 * permission itself). Reminders show while LIFTR is open in a tab or
 * installed as an app; a closed browser can't show them without a push server.
 */
const KEY = 'liftr.reminders'
export const DEFAULT_REMINDERS = { enabled: false, everyMin: 60, startHour: 9, endHour: 21 }

export function loadReminders() {
  try {
    return { ...DEFAULT_REMINDERS, ...JSON.parse(localStorage.getItem(KEY) || '{}') }
  } catch {
    return DEFAULT_REMINDERS
  }
}

export function saveReminders(settings) {
  localStorage.setItem(KEY, JSON.stringify(settings))
  window.dispatchEvent(new Event('liftr-reminders-changed'))
}

export const notificationsSupported = () => typeof window !== 'undefined' && 'Notification' in window

async function show(title, body) {
  // Through the service worker when there is one (works for the installed app), else directly.
  const reg = await navigator.serviceWorker?.getRegistration?.()
  if (reg) return reg.showNotification(title, { body, icon: '/icon-192.png', tag: 'liftr-water' })
  return new Notification(title, { body, icon: '/icon-192.png', tag: 'liftr-water' })
}

/** Mount once inside the logged-in layout. Checks every minute whether a reminder is due. */
export function useWaterReminders(enabledForUser) {
  useEffect(() => {
    if (!enabledForUser || !notificationsSupported()) return undefined
    const tick = async () => {
      const s = loadReminders()
      if (!s.enabled || Notification.permission !== 'granted') return
      const now = new Date()
      const hour = now.getHours()
      if (hour < s.startHour || hour >= s.endHour) return
      const last = Number(localStorage.getItem(`${KEY}.last`) || 0)
      if (Date.now() - last < s.everyMin * 60_000) return
      localStorage.setItem(`${KEY}.last`, String(Date.now()))
      try {
        const day = await hydrationApi.daily()
        if (day.totalMl >= day.goalMl) return // goal reached: no nagging
        await show('Time for some water', `You've had ${ml(day.totalMl)} of ${ml(day.goalMl)} today.`)
      } catch {
        // Offline or logged out: skip this one quietly.
      }
    }
    tick()
    const id = setInterval(tick, 60_000)
    return () => clearInterval(id)
  }, [enabledForUser])
}
