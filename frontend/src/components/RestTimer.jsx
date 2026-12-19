import { Pause, Play, RotateCcw, Timer } from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { Button, Card, CardTitle } from './ui'

const PRESETS = [60, 90, 120, 180]
const clock = (s) => `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`

/** A short beep with the Web Audio API (no sound file needed), plus a buzz on phones. */
function alarm() {
  try {
    const ctx = new (window.AudioContext || window.webkitAudioContext)()
    ;[0, 0.35, 0.7].forEach((at) => {
      const osc = ctx.createOscillator()
      const gain = ctx.createGain()
      osc.frequency.value = 880
      gain.gain.setValueAtTime(0.25, ctx.currentTime + at)
      gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + at + 0.25)
      osc.connect(gain).connect(ctx.destination)
      osc.start(ctx.currentTime + at)
      osc.stop(ctx.currentTime + at + 0.25)
    })
    setTimeout(() => ctx.close(), 1500)
  } catch {
    // No audio available: the screen still shows that rest is over.
  }
  navigator.vibrate?.([200, 100, 200])
}

/**
 * Rest timer between sets. It counts down to a fixed end time, so it stays right
 * even when the browser slows timers in a background tab.
 * `compact` is a one-row version for inside the Log workout form.
 */
export default function RestTimer({ compact = false }) {
  const [length, setLength] = useState(90)
  const [endsAt, setEndsAt] = useState(null)      // running: time it ends
  const [pausedLeft, setPausedLeft] = useState(null) // paused: seconds left
  const [now, setNow] = useState(() => Date.now())
  const [done, setDone] = useState(false)
  const fired = useRef(false)

  const running = endsAt != null
  const left = running ? Math.max(0, Math.ceil((endsAt - now) / 1000)) : pausedLeft ?? length

  useEffect(() => {
    if (!running) return undefined
    const id = setInterval(() => setNow(Date.now()), 250)
    return () => clearInterval(id)
  }, [running])

  useEffect(() => {
    if (running && left === 0 && !fired.current) {
      fired.current = true
      setEndsAt(null)
      setPausedLeft(null)
      setDone(true)
      alarm()
    }
  }, [running, left])

  const start = (seconds = pausedLeft ?? length) => {
    fired.current = false
    setDone(false)
    setNow(Date.now())
    setEndsAt(Date.now() + seconds * 1000)
    setPausedLeft(null)
  }
  const pause = () => { setPausedLeft(left); setEndsAt(null) }
  const reset = () => { setEndsAt(null); setPausedLeft(null); setDone(false) }
  const pick = (s) => { setLength(s); start(s) }
  const addTime = () => (running ? setEndsAt(endsAt + 15_000) : setPausedLeft(left + 15))

  const presets = (
    <div className="flex flex-wrap gap-1.5" role="group" aria-label="Rest length">
      {PRESETS.map((s) => (
        <button key={s} type="button" onClick={() => pick(s)}
          className={`h-8 rounded-full border px-3 text-xs font-medium transition-colors ${length === s ? 'border-energy bg-energy/12 text-energy' : 'border-ink-600 text-ink-300 hover:border-energy hover:text-energy'}`}>
          {s < 60 ? `${s} s` : `${s / 60 === Math.floor(s / 60) ? s / 60 : (s / 60).toFixed(1)} min`}
        </button>
      ))}
    </div>
  )
  const status = done ? 'Rest over. Next set!' : running ? 'Resting…' : pausedLeft != null ? 'Paused' : 'Pick a rest length or press Start'
  const controls = (
    <div className="flex gap-2">
      {running
        ? <Button type="button" size="sm" variant="secondary" onClick={pause}><Pause className="h-4 w-4" />Pause</Button>
        : <Button type="button" size="sm" onClick={() => start()}><Play className="h-4 w-4" />{pausedLeft != null ? 'Resume' : 'Start'}</Button>}
      <Button type="button" size="sm" variant="secondary" onClick={addTime} aria-label="Add 15 seconds">+15 s</Button>
      <Button type="button" size="sm" variant="ghost" onClick={reset} aria-label="Reset timer"><RotateCcw className="h-4 w-4" /></Button>
    </div>
  )

  if (compact) {
    return (
      <div className="flex flex-wrap items-center gap-3 rounded-xl border border-ink-700 bg-ink-800/60 p-3">
        <Timer className="h-5 w-5 text-energy" aria-hidden />
        <span className={`w-14 font-display text-xl font-semibold tabular-nums ${done ? 'text-energy' : ''}`} aria-live="polite" aria-label={`Rest timer ${clock(left)}`}>{clock(left)}</span>
        {presets}
        <div className="ml-auto">{controls}</div>
      </div>
    )
  }

  const total = running || pausedLeft != null ? Math.max(length, left) : length
  const size = 132, stroke = 10, r = (size - stroke) / 2, c = 2 * Math.PI * r
  const pct = done ? 1 : total > 0 ? left / total : 0
  return (
    <Card accent="energy">
      <CardTitle icon={Timer} tone="energy" title="Rest timer" subtitle="Beeps when it’s time for the next set" />
      <div className="flex flex-wrap items-center gap-5">
        <div className="relative shrink-0" style={{ width: size, height: size }}>
          <svg viewBox={`0 0 ${size} ${size}`} className="h-full w-full -rotate-90" aria-hidden>
            <circle cx={size / 2} cy={size / 2} r={r} fill="none" strokeWidth={stroke} className="stroke-ink-700" />
            <circle cx={size / 2} cy={size / 2} r={r} fill="none" strokeWidth={stroke} strokeLinecap="round" className="stroke-energy transition-[stroke-dashoffset] duration-300"
              strokeDasharray={c} strokeDashoffset={c * (1 - pct)} />
          </svg>
          <div className="absolute inset-0 grid place-items-center">
            <span className="font-display text-3xl font-semibold tabular-nums" aria-live="polite" aria-label={`Rest timer ${clock(left)}`}>{clock(left)}</span>
          </div>
        </div>
        <div className="min-w-0 flex-1 space-y-3">
          <p className={`text-sm ${done ? 'font-semibold text-energy' : 'text-ink-300'}`}>{status}</p>
          {presets}
          {controls}
        </div>
      </div>
    </Card>
  )
}
