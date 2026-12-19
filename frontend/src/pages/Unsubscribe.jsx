import { MailCheck, MailX } from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { errorMessage } from '../api/client'
import { userApi } from '../api/endpoints'
import { IconTile, LoadingSpinner } from '../components/ui'
import AuthLayout from '../layouts/AuthLayout'

/** Opened from the link in an email. One click: it unsubscribes as soon as the page loads. */
export default function Unsubscribe() {
  const [params] = useSearchParams()
  const [state, setState] = useState('working')
  const [error, setError] = useState('')
  const started = useRef(false)

  useEffect(() => {
    if (started.current) return // React's dev mode runs effects twice
    started.current = true
    const u = Number(params.get('u'))
    const t = params.get('t')
    if (!u || !t) { setState('error'); setError('This link is missing a part. Turn emails off in Settings instead.'); return }
    userApi.unsubscribe(u, t)
      .then(() => setState('done'))
      .catch((e) => { setState('error'); setError(errorMessage(e)) })
  }, [params])

  const back = <><Link to="/settings?tab=account" className="font-medium text-brand-400 hover:underline">Email settings</Link> · <Link to="/" className="font-medium text-brand-400 hover:underline">LIFTR AI home</Link></>

  if (state === 'working') return <AuthLayout title="Unsubscribing…"><LoadingSpinner /></AuthLayout>
  if (state === 'error') {
    return (
      <AuthLayout title="That didn’t work" footer={back}>
        <IconTile icon={MailX} tone="energy" size="lg" />
        <p className="mt-4 text-sm text-ink-300">{error}</p>
      </AuthLayout>
    )
  }
  return (
    <AuthLayout title="You’re unsubscribed" subtitle="We won’t send you the monthly PDF or other updates any more." footer={back}>
      <IconTile icon={MailCheck} tone="brand" size="lg" />
      <p className="mt-4 text-sm text-ink-300">
        You’ll still get a password reset email if you ask for one. Changed your mind? Turn emails back on in Settings, under Account.
      </p>
    </AuthLayout>
  )
}
