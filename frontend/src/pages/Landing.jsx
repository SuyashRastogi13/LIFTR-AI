import { ArrowRight, Bot, Droplets, Dumbbell, LineChart, ShieldCheck, Utensils } from 'lucide-react'
import { Link, Navigate } from 'react-router-dom'
import FloatingStats from '../components/FloatingStats'
import Logo from '../components/Logo'
import ThemeToggle from '../components/ThemeToggle'
import { IconTile } from '../components/ui'
import { useAuth } from '../context/AuthContext'
import { GuestButton } from '../components/Guest'
import { useSupportOptions } from '../hooks/supportOptions'

const FEATURES = [
  { icon: Utensils, tone: 'energy', title: 'Nutrition tracking', text: 'Log meals from a food database or your own recipes. Calories and macros add up against your targets.' },
  { icon: Dumbbell, tone: 'train', title: 'Workouts and plans', text: 'Record sets, reps and weight. Follow a template or your own weekly plan, and watch personal records grow.' },
  { icon: Bot, tone: 'brand', title: 'AI coach', text: 'Ask how your week went or what to train tomorrow. Answers are based on your own logs, not generic advice.' },
  { icon: Droplets, tone: 'water', title: 'Hydration', text: 'Quick-add water in one tap and see how close you are to the goal you set.' },
  { icon: LineChart, tone: 'weight', title: 'Progress charts', text: 'Weight and measurements over weeks and months, so you see the trend instead of daily noise.' },
  { icon: ShieldCheck, tone: 'brand', title: 'Private by design', text: 'Your data is only ever visible to you. Passwords are hashed and every request is checked.' },
]

export default function Landing() {
  const support = useSupportOptions()
  const { user } = useAuth()
  if (user) return <Navigate to="/dashboard" replace />

  return (
    <div className="min-h-screen overflow-hidden">
      <div className="pointer-events-none absolute inset-x-0 top-0 h-[600px] bg-[radial-gradient(ellipse_at_top,color-mix(in_oklab,var(--color-brand-400)_14%,transparent),transparent_60%)]" />
      <header className="relative mx-auto flex max-w-6xl items-center justify-between px-6 py-6">
        <Logo />
        <nav className="flex items-center gap-2">
          <ThemeToggle />
          <Link to="/login" className="rounded-xl px-4 py-2 text-sm text-ink-300 hover:text-ink-100">Log in</Link>
          <Link to="/register" className="rounded-xl bg-brand-400 px-4 py-2 text-sm font-medium text-ink-950 hover:bg-brand-300">Get started</Link>
        </nav>
      </header>

      <section className="relative mx-auto max-w-6xl px-6 pb-20 pt-16 text-center sm:pt-24">
        <FloatingStats />
        <p className="mx-auto w-fit rounded-full border border-ink-700 bg-ink-900 px-3 py-1 text-xs text-ink-300">
          Weight loss · muscle building · recomposition · general fitness
        </p>
        <h1 className="mx-auto mt-6 max-w-3xl font-display text-4xl font-bold leading-[1.05] tracking-tight sm:text-6xl">
          Your fitness data, <span className="text-brand-400">finally working for you.</span>
        </h1>
        <p className="mx-auto mt-6 max-w-xl text-lg text-ink-300">
          LIFTR AI tracks what you eat, lift, drink and weigh, and turns it into clear targets and an AI coach that knows your numbers.
        </p>
        <div className="mt-10 flex flex-wrap justify-center gap-3">
          <Link to="/register" className="inline-flex items-center gap-2 rounded-xl bg-brand-400 px-6 py-3 font-medium text-ink-950 hover:bg-brand-300">
            Start free <ArrowRight className="h-4 w-4" />
          </Link>
          <Link to="/login" className="rounded-xl border border-ink-600 px-6 py-3 font-medium text-ink-100 hover:bg-ink-800">I have an account</Link>
          <GuestButton />
        </div>
      </section>

      <section className="relative mx-auto grid max-w-6xl gap-4 px-6 pb-24 sm:grid-cols-2 lg:grid-cols-3">
        {FEATURES.map(({ icon, tone, title, text }) => (
          <div key={title} className={`stack stack-${tone} rounded-2xl border border-ink-700 bg-ink-900 p-6`}>
            <IconTile icon={icon} tone={tone} size="md" />
            <h3 className="mt-4 font-display font-semibold">{title}</h3>
            <p className="mt-2 text-sm text-ink-300">{text}</p>
          </div>
        ))}
      </section>

      <footer className="border-t border-ink-800 px-6 py-8 text-center text-xs text-ink-400">
        LIFTR AI gives general fitness information, not medical advice. Talk to a doctor before big changes to diet or training.
        <span className="mt-2 block">
          {support?.enabled && <><Link to="/support" className="underline hover:text-ink-200">Support LIFTR AI</Link> · </>}<Link to="/privacy" className="underline hover:text-ink-200">Privacy policy</Link> · <Link to="/terms" className="underline hover:text-ink-200">Terms of use</Link>
        </span>
      </footer>
    </div>
  )
}
