import { AlarmClock } from 'lucide-react'
import { useState } from 'react'
import { loadWorkoutReminder, notificationsSupported, saveWorkoutReminder } from '../hooks/reminders'
import { Card, CardTitle, Field, Select } from './ui'

const HOURS = Array.from({ length: 13 }, (_, i) => i + 10).map((h) => ({ value: String(h), label: `${String(h).padStart(2, '0')}:00` }))

/** Turn the missed-workout reminder on or off and choose when it checks. */
export default function WorkoutReminderCard() {
  const [s, setS] = useState(loadWorkoutReminder)
  const [permission, setPermission] = useState(() => (notificationsSupported() ? Notification.permission : 'unsupported'))

  const update = (patch) => {
    const next = { ...s, ...patch }
    setS(next)
    saveWorkoutReminder(next)
  }

  const toggle = async () => {
    if (!s.enabled && permission !== 'granted') {
      const result = await Notification.requestPermission()
      setPermission(result)
      if (result !== 'granted') return
    }
    update({ enabled: !s.enabled })
  }

  return (
    <Card accent="train">
      <CardTitle icon={AlarmClock} tone="train" title="Missed workout reminder" subtitle="A nudge when today’s planned workout isn’t logged" />
      {permission === 'unsupported' ? (
        <p className="text-sm text-ink-400">This browser can’t show notifications.</p>
      ) : (
        <div className="space-y-4">
          <label className="flex cursor-pointer items-center justify-between gap-3 rounded-xl border border-ink-700 bg-ink-800 px-3 py-2.5">
            <span className="text-sm">Remind me if I miss a planned workout</span>
            <input type="checkbox" role="switch" className="peer sr-only" checked={s.enabled} onChange={toggle} />
            <span aria-hidden className="relative h-6 w-11 shrink-0 rounded-full bg-ink-600 transition-colors peer-checked:bg-train peer-focus-visible:outline-2 peer-focus-visible:outline-train after:absolute after:left-0.5 after:top-0.5 after:h-5 after:w-5 after:rounded-full after:bg-white after:shadow after:transition-transform peer-checked:after:translate-x-5" />
          </label>
          {permission === 'denied' && (
            <p className="text-xs text-amber-300">Notifications are blocked for this site. Allow them in your browser’s site settings, then try again.</p>
          )}
          <Field label="Check at">
            <Select value={String(s.hour)} onChange={(e) => update({ hour: Number(e.target.value) })} options={HOURS} />
          </Field>
          <p className="text-xs text-ink-400">
            Uses your active plan. If today has a workout and nothing is logged by this time, you get one reminder. Works while LIFTR is open or installed as an app.
          </p>
        </div>
      )}
    </Card>
  )
}
