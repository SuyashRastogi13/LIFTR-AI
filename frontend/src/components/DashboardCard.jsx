/** A stat tile: label, big value, optional sub-line, optional icon and progress bar. */
export default function DashboardCard({ icon: Icon, label, value, sub, children, accent = false, className = "" }) {
  return (
    <div className={`rounded-2xl border p-4 ${className} ${accent ? 'border-brand-400/40 bg-brand-400/5' : 'border-ink-700 bg-ink-900'}`}>
      <div className="flex items-center justify-between text-sm text-ink-300">
        <span>{label}</span>
        {Icon && <Icon className="h-4 w-4 text-brand-400" aria-hidden />}
      </div>
      <p className="mt-2 font-display text-2xl font-semibold tracking-tight">{value}</p>
      {sub && <p className="mt-0.5 text-xs text-ink-400">{sub}</p>}
      {children && <div className="mt-3">{children}</div>}
    </div>
  )
}
