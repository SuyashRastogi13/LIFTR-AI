import { ArrowLeft } from 'lucide-react'
import { Link } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import Logo from './Logo'
import ThemeToggle from './ThemeToggle'

/**
 * Top bar for pages outside the app's sidebar (Support, Privacy, Terms, shared
 * cards): logo, a clear way back, and the theme switch. Logged-in people go
 * back to their dashboard, everyone else to the home page.
 */
export default function StandaloneHeader({ wide = false }) {
  const { user } = useAuth()
  const home = user ? '/dashboard' : '/'
  return (
    <header className={`mx-auto flex items-center justify-between gap-3 px-6 py-6 ${wide ? 'max-w-4xl' : 'max-w-3xl'}`}>
      <Link to={home} aria-label="LIFTR AI home"><Logo /></Link>
      <div className="flex items-center gap-2">
        <Link to={home} className="inline-flex h-9 items-center gap-1.5 rounded-xl border border-ink-600 px-3 text-sm font-medium text-ink-100 hover:border-brand-400 hover:text-brand-400">
          <ArrowLeft className="h-4 w-4" aria-hidden />{user ? 'Back to dashboard' : 'Back to home'}
        </Link>
        <ThemeToggle />
      </div>
    </header>
  )
}
