import { Trash2 } from 'lucide-react'
import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { errorMessage } from '../api/client'
import { userApi } from '../api/endpoints'
import { useAuth } from '../context/AuthContext'
import { Button, Card, ConfirmationDialog, ErrorMessage, Field, Input } from './ui'

/** Delete the account and every log in it. Needs the password, then a second confirmation. */
export default function DeleteAccountCard() {
  const { logout } = useAuth()
  const navigate = useNavigate()
  const [password, setPassword] = useState('')
  const [asking, setAsking] = useState(false)
  const [deleting, setDeleting] = useState(false)
  const [error, setError] = useState('')

  const confirm = async () => {
    setDeleting(true)
    setError('')
    try {
      await userApi.deleteAccount(password)
      logout()
      navigate('/', { replace: true })
    } catch (err) {
      setAsking(false)
      setError(errorMessage(err))
    } finally {
      setDeleting(false)
    }
  }

  return (
    <Card className="max-w-lg">
      <h2 className="font-display font-semibold">Delete account</h2>
      <p className="mt-1 text-sm text-ink-300">
        This deletes your account and everything in it: meals, workouts, water, weight, plans and AI chats. It can’t be undone. Download the PDF first if you want a copy.
      </p>
      <form className="mt-4 space-y-4" noValidate onSubmit={(e) => { e.preventDefault(); if (!password) return setError('Enter your password to continue.'); setError(''); setAsking(true) }}>
        <ErrorMessage message={error} />
        <Field label="Your password">
          <Input type="password" autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} />
        </Field>
        <Button type="submit" variant="danger"><Trash2 className="h-4 w-4" />Delete my account</Button>
      </form>
      <ConfirmationDialog open={asking} title="Delete your account?" loading={deleting} confirmLabel="Delete everything"
        message="Your account and all your data will be deleted now. This can’t be undone."
        onConfirm={confirm} onCancel={() => setAsking(false)} />
    </Card>
  )
}
