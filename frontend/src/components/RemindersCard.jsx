import { BellRing } from 'lucide-react'
import { useState } from 'react'
import { loadReminders, notificationsSupported, saveReminders } from '../hooks/reminders'
import { Card, CardTitle, Field, Select } from './ui'

const HOURS = Array.from({ length: 24 }, (_, h) => ({ value: String(h), label: `${String(h).padStart(2, '0')}:00` }))

/** Turn water reminders on or off and choose how often and between which hours. */
export default function RemindersCard() {
  const [s, setS] = useState(loadReminders)
  const [permission, setPermission] = useState(() => (notificationsSupported() ? Notification.permission : 'unsupported'))

  const update = (patch) => {
    const next = { ...s, ...patch }
    setS(next)
    saveReminders(next)
  }

  const toggle = async () => {
    if (!s.enabled && permission !== 'granted') {
      // Browsers only allow asking for permission after a click, like this one.
      const result = await Notification.requestPermission()
      setPermission(result)
      if (result !== 'granted') return
    }
    update({ enabled: !s.enabled })
  }

  return (
    <Card accent="water">
      <CardTitle icon={BellRing} tone="water" title="Reminders" subtitle="A nudge to drink, until you reach your goal" />
      {permission === 'unsupported' ? (
        <p className="text-sm text-ink-400">This browser can’t show notifications.</p>
      ) : (
        <div className="space-y-4">
          <label className="flex cursor-pointer items-center justify-between gap-3 rounded-xl border border-ink-700 bg-ink-800 px-3 py-2.5">
            <span className="text-sm">Remind me to drink water</span>
            <input type="checkbox" role="switch" className="peer sr-only" checked={s.enabled} onChange={toggle} />
            <span aria-hidden className="relative h-6 w-11 rounded-full bg-ink-600 transition-colors peer-checked:bg-water peer-focus-visible:outline-2 peer-focus-visible:outline-water after:absolute after:left-0.5 after:top-0.5 after:h-5 after:w-5 after:rounded-full after:bg-white after:shadow after:transition-transform peer-checked:after:translate-x-5" />
          </label>
          {permission === 'denied' && (
            <p className="text-xs text-amber-300">Notifications are blocked for this site. Allow them in your browser’s site settings, then try again.</p>
          )}
          <div className="grid grid-cols-3 gap-3">
            <Field label="Every">
              <Select value={String(s.everyMin)} onChange={(e) => update({ everyMin: Number(e.target.value) })}
                options={[30, 45, 60, 90, 120].map((m) => ({ value: String(m), label: m < 60 ? `${m} min` : `${m / 60} h`.replace('1.5 h', '1½ h') }))} />
            </Field>
            <Field label="From">
              <Select value={String(s.startHour)} onChange={(e) => update({ startHour: Number(e.target.value) })} options={HOURS.slice(0, 23)} />
            </Field>
            <Field label="Until">
              <Select value={String(s.endHour)} onChange={(e) => update({ endHour: Number(e.target.value) })}
                options={HOURS.slice(1).concat({ value: '24', label: '24:00' })} />
            </Field>
          </div>
          <p className="text-xs text-ink-400">
            Reminders show while LIFTR is open in a tab or installed as an app on this device. They stop for the day once you reach your goal.
          </p>
        </div>
      )}
    </Card>
  )
}
