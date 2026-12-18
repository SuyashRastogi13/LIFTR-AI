import { Link } from 'react-router-dom'
import Logo from '../components/Logo'
import ThemeToggle from '../components/ThemeToggle'
import FloatingStats from '../components/FloatingStats'

export default function AuthLayout({ title, subtitle, children, footer }) {
  return (
    <div className="grid min-h-screen lg:grid-cols-2">
      <div className="flex flex-col px-6 py-8 sm:px-12">
        <div className="flex items-center justify-between"><Link to="/" className="w-fit"><Logo /></Link><ThemeToggle /></div>
        <div className="mx-auto flex w-full max-w-sm flex-1 flex-col justify-center py-10">
          <h1 className="font-display text-3xl font-bold tracking-tight">{title}</h1>
          {subtitle && <p className="mt-2 text-sm text-ink-300">{subtitle}</p>}
          <div className="mt-8">{children}</div>
          {footer && <p className="mt-6 text-center text-sm text-ink-300">{footer}</p>}
        </div>
      </div>
      <div className="relative hidden overflow-hidden border-l border-ink-800 bg-ink-900 lg:block">
        <div className="absolute inset-0 bg-[radial-gradient(circle_at_30%_20%,color-mix(in_oklab,var(--color-brand-400)_18%,transparent),transparent_55%)]" />
        <FloatingStats variant="auth" />
        <div className="relative flex h-full flex-col justify-end p-12">
          <p className="font-display text-4xl font-bold leading-tight tracking-tight">
            Train with a plan.<br />Eat with a target.<br /><span className="text-brand-400">Coach that knows your numbers.</span>
          </p>
          <p className="mt-4 max-w-md text-ink-300">Log meals, workouts, water and weight in one place, and get guidance based on what you actually did.</p>
        </div>
      </div>
    </div>
  )
}
