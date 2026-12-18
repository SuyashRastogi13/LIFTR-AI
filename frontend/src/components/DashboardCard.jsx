import { IconTile } from './ui'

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

const TOP = { brand: 'border-t-brand-400', energy: 'border-t-energy', water: 'border-t-water', weight: 'border-t-weight', train: 'border-t-train' }
const STACK = { brand: 'stack-brand', energy: 'stack-energy', water: 'stack-water', weight: 'stack-weight', train: 'stack-train' }

/** A stat tile: coloured top strip, 3D icon tile, label, big value, optional sub-line and extra content. */
export default function DashboardCard({ icon: Icon, label, value, sub, children, tone = 'brand', className = '' }) {
  return (
    <div className={`stack ${STACK[tone] ?? ''} rounded-2xl border border-ink-700 border-t-4 ${TOP[tone] ?? TOP.brand} bg-ink-900 p-4 ${className}`}>
      <div className="flex items-center gap-2.5 text-sm text-ink-300">
        {Icon && <IconTile icon={Icon} tone={tone} size="sm" />}
        <span>{label}</span>
      </div>
      <p className="mt-3 font-display text-2xl font-semibold tracking-tight">{value}</p>
      {sub && <p className="mt-0.5 text-xs text-ink-400">{sub}</p>}
      {children && <div className="mt-3">{children}</div>}
    </div>
  )
}
