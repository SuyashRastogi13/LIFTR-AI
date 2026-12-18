/**
 * Tone classes per metric. Written out in full (not built from strings) so
 * Tailwind can find them when it scans the code.
 */
// eslint-disable-next-line react-refresh/only-export-components
export const TONES = {
  brand: { chip: 'bg-brand-400/12 text-brand-400', bar: 'bg-brand-400' },
  energy: { chip: 'bg-energy/12 text-energy', bar: 'bg-energy' },
  water: { chip: 'bg-water/12 text-water', bar: 'bg-water' },
  weight: { chip: 'bg-weight/12 text-weight', bar: 'bg-weight' },
  train: { chip: 'bg-train/12 text-train', bar: 'bg-train' },
  carbs: { chip: 'bg-carbs/12 text-carbs', bar: 'bg-carbs' },
  fat: { chip: 'bg-fat/12 text-fat', bar: 'bg-fat' },
}

/** A stat tile: coloured icon, label, big value, optional sub-line and extra content. */
export default function DashboardCard({ icon: Icon, label, value, sub, children, tone = 'brand', className = '' }) {
  const t = TONES[tone] ?? TONES.brand
  return (
    <div className={`rounded-2xl border border-ink-700 bg-ink-900 p-4 shadow-sm shadow-slate-900/[0.03] dark:shadow-none ${className}`}>
      <div className="flex items-center gap-2.5 text-sm text-ink-300">
        {Icon && <span className={`grid h-8 w-8 place-items-center rounded-lg ${t.chip}`}><Icon className="h-4 w-4" aria-hidden /></span>}
        <span>{label}</span>
      </div>
      <p className="mt-3 font-display text-2xl font-semibold tracking-tight">{value}</p>
      {sub && <p className="mt-0.5 text-xs text-ink-400">{sub}</p>}
      {children && <div className="mt-3">{children}</div>}
    </div>
  )
}
