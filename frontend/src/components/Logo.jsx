export default function Logo({ className = '' }) {
  return (
    <span className={`inline-flex items-center gap-2 font-display text-lg font-bold tracking-tight ${className}`}>
      <svg viewBox="0 0 32 32" className="h-7 w-7" aria-hidden>
        <rect width="32" height="32" rx="8" fill="#16181b" stroke="#2b2f34" />
        <path d="M10 8v16h13" fill="none" stroke="#c6f432" strokeWidth="4" strokeLinecap="round" strokeLinejoin="round" />
      </svg>
      LIFTR <span className="text-lime-400">AI</span>
    </span>
  )
}
