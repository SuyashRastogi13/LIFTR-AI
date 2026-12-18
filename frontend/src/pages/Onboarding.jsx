import { Navigate, useNavigate } from 'react-router-dom'
import { userApi } from '../api/endpoints'
import Logo from '../components/Logo'
import ProfileForm from '../components/ProfileForm'
import { LoadingSpinner } from '../components/ui'
import { useAuth } from '../context/AuthContext'

export default function Onboarding() {
  const { user, loading, refreshUser } = useAuth()
  const navigate = useNavigate()

  if (loading) return <LoadingSpinner className="min-h-screen" />
  if (!user) return <Navigate to="/login" replace />

  const save = async (values) => {
    await userApi.saveProfile(values)
    await refreshUser()
    navigate('/dashboard', { replace: true, state: { welcome: true } })
  }

  return (
    <div className="min-h-screen px-4 py-8 sm:px-6">
      <div className="mx-auto max-w-2xl">
        <Logo />
        <div className="mt-10">
          <p className="text-sm font-medium text-brand-400">Step 2 of 2</p>
          <h1 className="mt-1 font-display text-3xl font-bold tracking-tight">Set up your fitness profile</h1>
          <p className="mt-2 text-ink-300">We use this to estimate your daily calories and protein. You can change any of it later in Settings.</p>
        </div>
        <div className="mt-8 rounded-2xl border border-ink-700 bg-ink-900 p-5 sm:p-8">
          <ProfileForm initial={{ fullName: user.fullName }} onSave={save} submitLabel="Calculate my targets" />
        </div>
      </div>
    </div>
  )
}
