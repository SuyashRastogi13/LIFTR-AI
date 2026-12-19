import { MailCheck } from 'lucide-react'
import { useEffect, useState } from 'react'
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
  // After sending, "Resend link" waits a minute, so people don't fire off many emails.
  const [wait, setWait] = useState(0)
  const [resent, setResent] = useState(false)

  useEffect(() => {
    if (wait <= 0) return undefined
    const t = setTimeout(() => setWait((w) => w - 1), 1000)
    return () => clearTimeout(t)
  }, [wait])

  const send = async () => {
    await authApi.forgotPassword(email.trim())
    setWait(60)
  }

  const resend = async () => {
    setError('')
    setSubmitting(true)
    try {
      await send()
      setResent(true)
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setSubmitting(false)
    }
  }

  const onSubmit = async (e) => {
    e.preventDefault()
    setError('')
    if (!/^\S+@\S+\.\S+$/.test(email.trim())) {
      setError('Enter the email you signed up with.')
      return
    }
    setSubmitting(true)
    try {
      await send()
      setResent(false)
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
        <ErrorMessage message={error} />
        {resent && wait > 0 && <p className="mt-3 text-sm text-brand-400" role="status">We sent a new link. Only the newest emails need checking; any unused link still works for 30 minutes.</p>}
        <Button className="mt-4 w-full" loading={submitting} disabled={wait > 0} onClick={resend}>
          {wait > 0 ? `Resend link in ${wait} s` : 'Resend link'}
        </Button>
        <Button variant="secondary" className="mt-2 w-full" onClick={() => { setSent(false); setError('') }}>Use a different email</Button>
        <p className="mt-3 text-xs text-ink-400">You can ask for up to 3 links an hour.</p>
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
