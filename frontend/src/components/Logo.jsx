export default function Logo({ className = '' }) {
  return (
    <span className={`inline-flex items-center gap-2 font-display text-lg font-bold tracking-tight ${className}`}>
      <svg viewBox="0 0 32 32" className="h-7 w-7" aria-hidden>
        <rect width="32" height="32" rx="8" className="fill-ink-800 stroke-ink-600" />
        <path d="M10 8v16h13" fill="none" className="stroke-brand-400" strokeWidth="4" strokeLinecap="round" strokeLinejoin="round" />
      </svg>
      LIFTR <span className="text-brand-400">AI</span>
    </span>
  )
}
