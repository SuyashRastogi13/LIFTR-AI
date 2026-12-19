import { Link } from 'react-router-dom'
import Logo from '../components/Logo'
import ThemeToggle from '../components/ThemeToggle'

const SECTIONS = [
  ['What we collect', [
    'Your account: name, email address and password. The password is stored only as a one-way hash, never as plain text.',
    'Your fitness profile: age, height, weight, sex, goal, activity level, experience and diet preference.',
    'What you log: meals, water, workouts, plans, weight and body measurements, and your chats with the AI coach.',
    'Settings you choose, such as the monthly PDF email. Reminder settings stay on your own device.',
    'Guest mode creates a temporary account with sample data and no email. It is deleted, with everything in it, 24 hours after it starts, unless you save it as a normal account.',
    'Suggestions you send from the Suggestions page, with your name and email so we can reply.',
  ]],
  ['How we use it', [
    'To show your dashboard, charts, targets, XP level and badges.',
    'To answer the AI coach: your question and a short summary of your recent logs are sent to Google’s Gemini API to write the reply.',
    'To send emails you need: the welcome email, password reset links, and the monthly PDF if you turned it on. Emails are sent through Brevo.',
    'A simple visit count: which page was opened (only the first part of the address, like /dashboard) and a daily visitor count. No cookies are used, and IP addresses are not stored; a one-way code that changes every day lets us count a visitor once a day.',
    'Error reports: if the app crashes, the error and the page address (without anything after a ?) may be sent to Sentry so it can be fixed. No IP address, cookies or what you typed are included.',
    'We don’t sell your data or show ads.',
  ]],
  ['Who can see it', [
    'Only you. Every request is checked against your login, and one person’s data is never shown to another.',
    'Except what you share on purpose: a “Share my progress” link shows your level, XP, streak, workout and record counts, badges and, if you choose, your first name, to anyone who has the link. It never shows your email, weight or logs. You can delete a share link at any time.',
    'The app runs on Render (web server and database). Google (AI replies), Brevo (emails) and Sentry (error reports) only get what each step above needs.',
  ]],
  ['The browser extension', [
    'The LIFTR AI extension uses the same account and server as this website.',
    'It stores only your login token, your name and the server address, in the extension’s own storage on your device.',
    'It doesn’t read the pages you visit or your browsing history.',
  ]],
  ['Your choices', [
    'Download a PDF of this month so far from the Dashboard, or of all your data in Settings, then Account.',
    'Delete your account in Settings, then Account. This deletes your account and everything you logged, straight away.',
    'Turn the monthly PDF email, or all emails, on or off in Settings, then Account. Every email also has a one-click unsubscribe link. Password reset emails are still sent when you ask for one.',
  ]],
  ['Questions', [
    'Open an issue on the project’s GitHub page: github.com/SuyashRastogi13/LIFTR-AI.',
  ]],
]

/** Privacy policy. Public, linked from the landing page footer and sign-up. */
export default function Privacy() {
  return (
    <div className="min-h-screen">
      <header className="mx-auto flex max-w-3xl items-center justify-between px-6 py-6">
        <Link to="/" aria-label="LIFTR AI home"><Logo /></Link>
        <ThemeToggle />
      </header>
      <main className="mx-auto max-w-3xl px-6 pb-16">
        <h1 className="font-display text-3xl font-bold tracking-tight">Privacy policy</h1>
        <p className="mt-2 text-sm text-ink-400">Last updated 19 December 2026. Covers the LIFTR AI website and browser extension. See also the <Link to="/terms" className="text-brand-400 hover:underline">terms of use</Link>.</p>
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
