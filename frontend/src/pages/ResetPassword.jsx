import { useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { errorMessage } from '../api/client'
import { authApi } from '../api/endpoints'
import { Button, ErrorMessage, Field, Input } from '../components/ui'
import AuthLayout from '../layouts/AuthLayout'

/** Step 2: the link from the email opens this page with ?token=... */
export default function ResetPassword() {
  const [params] = useSearchParams()
  const token = params.get('token') ?? ''
  const navigate = useNavigate()
  const [form, setForm] = useState({ password: '', confirm: '' })
  const [error, setError] = useState('')
  const [done, setDone] = useState(false)
  const [submitting, setSubmitting] = useState(false)

  const set = (k) => (e) => { const v = e.target.value; setForm((f) => ({ ...f, [k]: v })) }

  const onSubmit = async (e) => {
    e.preventDefault()
    setError('')
    if (form.password.length < 8 || !/[A-Za-z]/.test(form.password) || !/\d/.test(form.password)) {
      setError('Use at least 8 characters, with a letter and a number.')
      return
    }
    if (form.password !== form.confirm) {
      setError('The two passwords don’t match.')
      return
    }
    setSubmitting(true)
    try {
      await authApi.resetPassword(token, form.password)
      setDone(true)
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setSubmitting(false)
    }
  }

  const footer = <Link to="/forgot-password" className="font-medium text-brand-400 hover:underline">Ask for a new link</Link>

  if (!token) {
    return (
      <AuthLayout title="This link isn’t complete" subtitle="Open the link from your email again, or ask for a new one." footer={footer}>
        <Button className="w-full" onClick={() => navigate('/forgot-password')}>Ask for a new link</Button>
      </AuthLayout>
    )
  }

  if (done) {
    return (
      <AuthLayout title="Password changed" subtitle="You can log in with your new password now.">
        <Button size="lg" className="w-full" onClick={() => navigate('/login', { replace: true })}>Log in</Button>
      </AuthLayout>
    )
  }

  return (
    <AuthLayout title="Choose a new password" subtitle="At least 8 characters, with a letter and a number." footer={footer}>
      <form onSubmit={onSubmit} className="space-y-4" noValidate>
        <ErrorMessage message={error} />
        <Field label="New password">
          <Input type="password" autoComplete="new-password" value={form.password} onChange={set('password')} />
        </Field>
        <Field label="Repeat new password">
          <Input type="password" autoComplete="new-password" value={form.confirm} onChange={set('confirm')} />
        </Field>
        <Button type="submit" size="lg" className="w-full" loading={submitting}>Save new password</Button>
      </form>
    </AuthLayout>
  )
}
