import { Clock, LogOut, Save, UserRound } from 'lucide-react'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { errorMessage, fieldErrors } from '../api/client'
import { userApi } from '../api/endpoints'
import { useAuth } from '../context/AuthContext'
import { Button, ErrorMessage, Field, Input, Modal } from './ui'

/** "Try as guest": opens a temporary account full of sample data. */
export function GuestButton({ className = '', size = 'lg', variant = 'secondary' }) {
  const { startGuest } = useAuth()
  const navigate = useNavigate()
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const start = async () => {
    setBusy(true); setError('')
    try {
      await startGuest()
      navigate('/dashboard')
    } catch (e) {
      setError(errorMessage(e))
      setBusy(false)
    }
  }
  return (
    <div className={className}>
      <Button type="button" variant={variant} size={size} className="w-full" loading={busy} onClick={start}>
        <UserRound className="h-4 w-4" />Try as guest
      </Button>
      {error && <p className="mt-2 text-sm text-red-400">{error}</p>}
    </div>
  )
}

/** The form that turns a guest into a normal account, keeping all their data. */
export function SaveGuestForm({ onSaved }) {
  const { saveGuest } = useAuth()
  const [form, setForm] = useState({ fullName: '', email: '', password: '' })
  const [errors, setErrors] = useState({})
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const set = (k) => (e) => { const v = e.target.value; setForm((f) => ({ ...f, [k]: v })) }

  const submit = async (e) => {
    e.preventDefault()
    setBusy(true); setError(''); setErrors({})
    try {
      await saveGuest(form)
      onSaved?.()
    } catch (err) {
      setErrors(fieldErrors(err))
      setError(errorMessage(err))
    } finally {
      setBusy(false)
    }
  }

  return (
    <form onSubmit={submit} className="space-y-4">
      <ErrorMessage message={error} />
      <Field label="Your name" error={errors.fullName}><Input required maxLength={100} autoComplete="name" value={form.fullName} onChange={set('fullName')} /></Field>
      <Field label="Email" error={errors.email}><Input type="email" required autoComplete="email" value={form.email} onChange={set('email')} /></Field>
      <Field label="Password" error={errors.password} hint="At least 8 characters, with a letter and a number">
        <Input type="password" required minLength={8} autoComplete="new-password" value={form.password} onChange={set('password')} />
      </Field>
      <p className="text-xs text-ink-400">
        Everything you logged as a guest stays. By saving you agree to the <Link to="/terms" className="text-brand-400 hover:underline">terms</Link> and <Link to="/privacy" className="text-brand-400 hover:underline">privacy policy</Link>.
      </p>
      <Button type="submit" loading={busy}><Save className="h-4 w-4" />Save my account</Button>
    </form>
  )
}

function hoursLeft(expiresAt) {
  const ms = new Date(expiresAt).getTime() - Date.now()
  return Math.max(1, Math.round(ms / 3600000))
}

/** Strip at the top of every page while in guest mode. */
export function GuestBanner() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const [saving, setSaving] = useState(false)
  const [leaving, setLeaving] = useState(false)
  if (!user?.guest) return null

  const leave = async () => {
    setLeaving(true)
    await userApi.leaveGuest().catch(() => {})
    logout()
    navigate('/', { replace: true })
  }

  return (
    <>
      <div className="border-b border-energy/30 bg-energy/10 px-4 py-2.5 sm:px-6 lg:px-10">
        <div className="mx-auto flex max-w-7xl flex-wrap items-center gap-x-4 gap-y-2 text-sm">
          <span className="flex items-center gap-2 text-ink-100">
            <Clock className="h-4 w-4 text-energy" aria-hidden />
            <span><strong className="font-semibold">Guest mode</strong> with sample data. It’s deleted in about {hoursLeft(user.guestExpiresAt)} h unless you save it.</span>
          </span>
          <span className="ml-auto flex gap-2">
            <Button size="sm" onClick={() => setSaving(true)}><Save className="h-4 w-4" />Save my account</Button>
            <Button size="sm" variant="secondary" loading={leaving} onClick={leave}><LogOut className="h-4 w-4" />Leave guest mode</Button>
          </span>
        </div>
      </div>
      <Modal open={saving} title="Save your account" onClose={() => setSaving(false)}>
        <SaveGuestForm onSaved={() => setSaving(false)} />
      </Modal>
    </>
  )
}

/** Shown instead of a feature guests can't use. */
export function GuestNote({ text }) {
  const [saving, setSaving] = useState(false)
  return (
    <div className="rounded-xl border border-energy/30 bg-energy/10 p-4 text-sm">
      <p className="text-ink-200">{text}</p>
      <Button size="sm" className="mt-3" onClick={() => setSaving(true)}><Save className="h-4 w-4" />Save my account</Button>
      <Modal open={saving} title="Save your account" onClose={() => setSaving(false)}>
        <SaveGuestForm onSaved={() => setSaving(false)} />
      </Modal>
    </div>
  )
}
