import { MailCheck } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { errorMessage } from '../api/client'
import { authApi } from '../api/endpoints'
import { Button, ErrorMessage, Field, IconTile, Input } from '../components/ui'
import AuthLayout from '../layouts/AuthLayout'

/**
 * Step 1 of "forgot password": ask for the email. The server answers the same
 * way whether or not the account exists, so this page always says "check your email".
 */
export default function ForgotPassword() {
  const [email, setEmail] = useState('')
  const [sent, setSent] = useState(false)
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  const onSubmit = async (e) => {
    e.preventDefault()
    setError('')
    if (!/^\S+@\S+\.\S+$/.test(email.trim())) {
      setError('Enter the email you signed up with.')
      return
    }
    setSubmitting(true)
    try {
      await authApi.forgotPassword(email.trim())
      setSent(true)
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setSubmitting(false)
    }
  }

  const back = <>Remembered it? <Link to="/login" className="font-medium text-brand-400 hover:underline">Back to log in</Link></>

  if (sent) {
    return (
      <AuthLayout title="Check your email" subtitle="The link works once and expires in 30 minutes." footer={back}>
        <div className="flex items-start gap-3 rounded-xl border border-brand-400/25 bg-brand-400/5 p-4">
          <IconTile icon={MailCheck} tone="brand" size="md" />
          <p className="text-sm text-ink-200">
            If <strong>{email.trim()}</strong> has a LIFTR AI account, we’ve sent it a link to choose a new password.
            It can take a minute or two. Check your spam folder too.
          </p>
        </div>
        <Button variant="secondary" className="mt-4 w-full" onClick={() => setSent(false)}>Use a different email</Button>
      </AuthLayout>
    )
  }

  return (
    <AuthLayout title="Forgot your password?" subtitle="Enter your email and we’ll send you a link to choose a new one." footer={back}>
      <form onSubmit={onSubmit} className="space-y-4" noValidate>
        <ErrorMessage message={error} />
        <Field label="Email">
          <Input type="email" autoComplete="email" required value={email} onChange={(e) => setEmail(e.target.value)} />
        </Field>
        <Button type="submit" size="lg" className="w-full" loading={submitting}>Send reset link</Button>
      </form>
    </AuthLayout>
  )
}
