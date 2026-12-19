import { Link } from 'react-router-dom'
import Logo from '../components/Logo'
import ThemeToggle from '../components/ThemeToggle'

const SECTIONS = [
  ['Using LIFTR AI', [
    'LIFTR AI is a free fitness tracker made as a student project. You can use it to log meals, water, workouts and weight, and to get suggestions from an AI coach.',
    'You need to be at least 13 years old to make an account.',
    'Keep your password to yourself. You’re responsible for what happens in your account.',
  ]],
  ['Not medical advice', [
    'Targets, plans and AI coach answers are general fitness information, not medical, nutrition or rehabilitation advice.',
    'AI answers can be wrong. Check anything important, and talk to a doctor before big changes to your diet or training, or if you have a health condition or injury.',
    'Stop any exercise that hurts.',
  ]],
  ['Fair use', [
    'Don’t try to break into other people’s accounts, overload the service, or misuse the AI coach.',
    'We may limit or close accounts that do.',
  ]],
  ['Your data', [
    'Your data stays yours. You can download it as a PDF or delete your account at any time. See the privacy policy for details.',
  ]],
  ['The service', [
    'LIFTR AI runs on free hosting, so it can be slow to wake up, and features may change or stop.',
    'It’s provided as is, without any guarantee. Keep your own copy of anything important by downloading the PDF.',
  ]],
  ['Questions', [
    'Open an issue on the project’s GitHub page: github.com/SuyashRastogi13/LIFTR-AI.',
  ]],
]

/** Terms of use. Public, linked from the landing page footer and sign-up. */
export default function Terms() {
  return (
    <div className="min-h-screen">
      <header className="mx-auto flex max-w-3xl items-center justify-between px-6 py-6">
        <Link to="/" aria-label="LIFTR AI home"><Logo /></Link>
        <ThemeToggle />
      </header>
      <main className="mx-auto max-w-3xl px-6 pb-16">
        <h1 className="font-display text-3xl font-bold tracking-tight">Terms of use</h1>
        <p className="mt-2 text-sm text-ink-400">Last updated 19 December 2026. Covers the LIFTR AI website and browser extension. See also the <Link to="/privacy" className="text-brand-400 hover:underline">privacy policy</Link>.</p>
        <div className="mt-8 space-y-8">
          {SECTIONS.map(([heading, items]) => (
            <section key={heading}>
              <h2 className="font-display text-lg font-semibold">{heading}</h2>
              <ul className="mt-3 list-disc space-y-2 pl-5 text-sm leading-relaxed text-ink-300">
                {items.map((t) => <li key={t}>{t}</li>)}
              </ul>
            </section>
          ))}
        </div>
      </main>
    </div>
  )
}
