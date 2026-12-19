import { Navigate, Outlet, useLocation } from 'react-router-dom'
import Navbar from '../components/Navbar'
import Sidebar from '../components/Sidebar'
import SiteGuide from '../components/SiteGuide'
import { GuestBanner } from '../components/Guest'
import { LoadingSpinner } from '../components/ui'
import { useAuth } from '../context/AuthContext'
import { useWaterReminders, useWorkoutReminder } from '../hooks/reminders'

/**
 * Layout for logged-in pages, and the route guard:
 * - not logged in  -> /login
 * - no profile yet -> /onboarding
 */
export default function AppLayout() {
  const { user, loading } = useAuth()
  const location = useLocation()
  // Hooks must run on every render, so this sits above the early returns.
  useWaterReminders(Boolean(user?.profileCompleted))
  useWorkoutReminder(Boolean(user?.profileCompleted))

  if (loading) return <LoadingSpinner className="min-h-screen" />
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />
  if (!user.profileCompleted) return <Navigate to="/onboarding" replace />

  return (
    <div className="flex min-h-screen">
      <Sidebar />
      <div className="min-w-0 flex-1">
        <Navbar />
        <GuestBanner />
        <main className="mx-auto w-full max-w-7xl px-4 pb-24 pt-6 sm:px-6 lg:px-10 lg:pb-24 lg:pt-10">
          <Outlet />
        </main>
      </div>
      <SiteGuide />
    </div>
  )
}
