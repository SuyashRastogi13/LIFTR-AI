import { useState } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { errorMessage, fieldErrors } from '../api/client'
import { Button, ErrorMessage, Field, Input } from '../components/ui'
import { useAuth } from '../context/AuthContext'
import AuthLayout from '../layouts/AuthLayout'

export default function Register() {
  const { user, register } = useAuth()
  const navigate = useNavigate()
  const [form, setForm] = useState({ fullName: '', email: '', password: '' })
  const [errors, setErrors] = useState({})
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  if (user) return <Navigate to="/dashboard" replace />

  const set = (key) => (e) => { const v = e.target.value; setForm((f) => ({ ...f, [key]: v })) }

  const onSubmit = async (e) => {
    e.preventDefault()
    setError('')
    setErrors({})
    setSubmitting(true)
    try {
      await register(form)
      navigate('/onboarding', { replace: true })
    } catch (err) {
      setErrors(fieldErrors(err))
      setError(errorMessage(err))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthLayout title="Create your account" subtitle="It takes a minute. Next, we’ll set up your fitness profile."
      footer={<>Already have an account? <Link to="/login" className="font-medium text-brand-400 hover:underline">Log in</Link></>}>
      <form onSubmit={onSubmit} className="space-y-4" noValidate>
        <ErrorMessage message={Object.keys(errors).length ? '' : error} />
        <Field label="Full name" error={errors.fullName}>
          <Input autoComplete="name" value={form.fullName} onChange={set('fullName')} aria-invalid={!!errors.fullName} />
        </Field>
        <Field label="Email" error={errors.email}>
          <Input type="email" autoComplete="email" value={form.email} onChange={set('email')} aria-invalid={!!errors.email} />
        </Field>
        <Field label="Password" error={errors.password} hint="At least 8 characters, with a letter and a number.">
          <Input type="password" autoComplete="new-password" value={form.password} onChange={set('password')} aria-invalid={!!errors.password} />
        </Field>
        <Button type="submit" size="lg" className="w-full" loading={submitting}>Create account</Button>
        <p className="text-center text-xs text-ink-400">By creating an account you agree to the <Link to="/terms" className="underline hover:text-ink-200">terms of use</Link> and <Link to="/privacy" className="underline hover:text-ink-200">privacy policy</Link>.</p>
      </form>
    </AuthLayout>
  )
}
