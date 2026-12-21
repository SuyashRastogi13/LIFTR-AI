import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { errorMessage } from '../api/client'
import { Button, ErrorMessage, Field, Input } from '../components/ui'
import { GuestButton } from '../components/Guest'
import { useAuth } from '../context/AuthContext'
import AuthLayout from '../layouts/AuthLayout'

const REMEMBER_KEY = 'liftr.rememberMe'

export default function Login() {
  const { user, login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  // "Remember me" keeps this device signed in for 30 days instead of 1. We remember the last choice.
  const [form, setForm] = useState(() => ({ email: '', password: '', rememberMe: localStorage.getItem(REMEMBER_KEY) !== 'false' }))
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  if (user) return <Navigate to="/dashboard" replace />

  const onSubmit = async (e) => {
    e.preventDefault()
    setError('')
    setSubmitting(true)
    try {
      localStorage.setItem(REMEMBER_KEY, String(form.rememberMe))
      await login(form)
      navigate(location.state?.from ?? '/dashboard', { replace: true })
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthLayout title="Welcome back" subtitle="Log in to see today’s numbers."
      footer={<>New to LIFTR AI? <Link to="/register" className="font-medium text-brand-400 hover:underline">Create an account</Link></>}>
      <form onSubmit={onSubmit} className="space-y-4" noValidate>
        <ErrorMessage message={error} />
        <Field label="Email">
          <Input type="email" autoComplete="email" required value={form.email}
            onChange={(e) => { const v = e.target.value; setForm((f) => ({ ...f, email: v })) }} />
        </Field>
        <Field label="Password">
          <Input type="password" autoComplete="current-password" required value={form.password}
            onChange={(e) => { const v = e.target.value; setForm((f) => ({ ...f, password: v })) }} />
        </Field>
        <div className="-mt-1 flex items-center justify-between gap-3 text-sm">
          <label className="flex cursor-pointer items-center gap-2 text-ink-300"
            title="Stay signed in on this device for 30 days. Leave it off on a shared computer.">
            <input type="checkbox" className="h-4 w-4 accent-brand-400" checked={form.rememberMe}
              onChange={(e) => { const v = e.target.checked; setForm((f) => ({ ...f, rememberMe: v })) }} />
            Remember me for 30 days
          </label>
          <Link to="/forgot-password" className="font-medium text-brand-400 hover:underline">Forgot password?</Link>
        </div>
        <Button type="submit" size="lg" className="w-full" loading={submitting}>Log in</Button>
      </form>
      <div className="my-5 flex items-center gap-3 text-xs text-ink-400"><span className="h-px flex-1 bg-ink-700" />or<span className="h-px flex-1 bg-ink-700" /></div>
      <GuestButton />
      <p className="mt-2 text-center text-xs text-ink-400">Look around with sample data. No email needed.</p>
    </AuthLayout>
  )
}
