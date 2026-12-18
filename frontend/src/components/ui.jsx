import { AlertCircle, Inbox, Loader2, X } from 'lucide-react'
import { useEffect } from 'react'

// Small reusable building blocks. Every page uses these, so the look stays consistent.

export function Button({ variant = 'primary', size = 'md', loading = false, className = '', children, ...props }) {
  const base = 'inline-flex items-center justify-center gap-2 rounded-xl font-medium transition-colors disabled:opacity-50 disabled:cursor-not-allowed focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brand-400'
  const sizes = { sm: 'h-8 px-3 text-sm', md: 'h-10 px-4 text-sm', lg: 'h-12 px-6 text-base' }
  const variants = {
    primary: 'bg-brand-400 text-white shadow-sm shadow-brand-500/20 hover:bg-brand-300 dark:text-ink-950',
    // Outlined: white face, thin border; turns brand-coloured on hover.
    secondary: 'bg-ink-900 text-ink-100 border border-ink-600 shadow-sm hover:border-brand-400 hover:text-brand-400',
    ghost: 'text-ink-300 hover:text-ink-100 hover:bg-ink-700',
    danger: 'bg-red-500/15 text-red-300 hover:bg-red-500/25 border border-red-500/30',
  }
  return (
    <button className={`${base} ${sizes[size]} ${variants[variant]} ${className}`} disabled={loading || props.disabled} {...props}>
      {loading && <Loader2 className="h-4 w-4 animate-spin" aria-hidden />}
      {children}
    </button>
  )
}

export function Field({ label, error, hint, children, className = '' }) {
  return (
    <label className={`block ${className}`}>
      {label && <span className="mb-1.5 block text-sm font-medium text-ink-100">{label}</span>}
      {children}
      {error ? <span className="mt-1 block text-xs text-red-300">{error}</span>
        : hint && <span className="mt-1 block text-xs text-ink-400">{hint}</span>}
    </label>
  )
}

const inputClass = 'w-full h-10 rounded-xl border border-ink-600 bg-ink-800 px-3 text-sm text-ink-100 placeholder:text-ink-400 focus:border-brand-400 focus:outline-none focus:ring-1 focus:ring-brand-400 aria-invalid:border-red-400'

export function Input({ className = '', ...props }) {
  return <input className={`${inputClass} ${className}`} {...props} />
}

export function Select({ options, className = '', ...props }) {
  return (
    <select className={`${inputClass} ${className}`} {...props}>
      {options.map((o) => <option key={o.value} value={o.value}>{o.label}</option>)}
    </select>
  )
}

export function Textarea({ className = '', ...props }) {
  return <textarea className={`${inputClass} h-auto py-2 ${className}`} {...props} />
}

/** Text colour per tone. IconTile uses it, and icon-3d takes its tint from it. */
const TONE_TEXT = {
  brand: 'text-brand-400', energy: 'text-energy', water: 'text-water', weight: 'text-weight',
  train: 'text-train', carbs: 'text-carbs', fat: 'text-fat',
}

/** Coloured strip along the top edge of a card, one colour per section. */
const TONE_TOP = {
  brand: 'border-t-brand-400', energy: 'border-t-energy', water: 'border-t-water', weight: 'border-t-weight',
  train: 'border-t-train', carbs: 'border-t-carbs', fat: 'border-t-fat',
}

const TILE_SIZES = {
  sm: 'h-8 w-8 rounded-lg [&>svg]:h-4 [&>svg]:w-4',
  md: 'h-10 w-10 rounded-xl [&>svg]:h-5 [&>svg]:w-5',
  lg: 'h-12 w-12 rounded-2xl [&>svg]:h-6 [&>svg]:w-6',
}

/** An icon sitting in a soft tinted square with a slight 3D edge (see icon-3d in index.css). */
export function IconTile({ icon: Icon, tone = 'brand', size = 'md', className = '' }) {
  return (
    <span className={`icon-3d grid shrink-0 place-items-center ${TILE_SIZES[size]} ${TONE_TEXT[tone] ?? TONE_TEXT.brand} ${className}`}>
      <Icon aria-hidden />
    </span>
  )
}

/** White surface. Pass `accent` (a tone name) for a coloured top strip. */
export function Card({ className = '', accent, children }) {
  const top = accent ? `border-t-4 ${TONE_TOP[accent] ?? ''}` : ''
  return <section className={`rounded-2xl border border-ink-700 bg-ink-900 p-5 shadow-raised ${top} ${className}`}>{children}</section>
}

/** Card heading row: icon tile, title, optional sub-line and an action on the right. */
export function CardTitle({ icon, tone = 'brand', title, subtitle, action }) {
  return (
    <div className="mb-4 flex items-start justify-between gap-3">
      <div className="flex items-center gap-3">
        {icon && <IconTile icon={icon} tone={tone} size="md" />}
        <div>
          <h2 className="font-display font-semibold leading-tight">{title}</h2>
          {subtitle && <p className="mt-0.5 text-xs text-ink-400">{subtitle}</p>}
        </div>
      </div>
      {action}
    </div>
  )
}

export function PageHeader({ title, subtitle, actions, icon, tone = 'brand' }) {
  return (
    <div className="mb-6 flex flex-wrap items-end justify-between gap-4">
      <div className="flex items-center gap-4">
        {icon && <IconTile icon={icon} tone={tone} size="lg" className="hidden sm:grid" />}
        <div>
          <h1 className="font-display text-2xl font-bold tracking-tight sm:text-3xl">{title}</h1>
          {subtitle && <p className="mt-1 text-sm text-ink-300">{subtitle}</p>}
        </div>
      </div>
      {actions && <div className="flex flex-wrap gap-2">{actions}</div>}
    </div>
  )
}

export function LoadingSpinner({ label = 'Loading…', className = '' }) {
  return (
    <div className={`flex items-center justify-center gap-2 py-10 text-sm text-ink-300 ${className}`} role="status">
      <Loader2 className="h-5 w-5 animate-spin text-brand-400" aria-hidden />
      {label}
    </div>
  )
}

export function ErrorMessage({ message, onRetry }) {
  if (!message) return null
  return (
    <div className="flex items-start gap-3 rounded-xl border border-red-500/30 bg-red-500/10 p-3 text-sm text-red-200" role="alert">
      <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" aria-hidden />
      <span className="flex-1">{message}</span>
      {onRetry && <button className="font-medium underline" onClick={onRetry}>Retry</button>}
    </div>
  )
}

export function EmptyState({ icon: Icon = Inbox, title, text, action }) {
  return (
    <div className="flex flex-col items-center justify-center rounded-2xl border border-dashed border-ink-600 px-6 py-10 text-center">
      <IconTile icon={Icon} tone="brand" size="md" className="mb-3" />
      <p className="font-medium">{title}</p>
      {text && <p className="mt-1 max-w-sm text-sm text-ink-300">{text}</p>}
      {action && <div className="mt-4">{action}</div>}
    </div>
  )
}

export function ProgressBar({ value, max, color = 'bg-brand-400', label }) {
  const pct = max > 0 ? Math.min(100, Math.round((value / max) * 100)) : 0
  const over = max > 0 && value > max
  return (
    <div>
      <div className="h-2 overflow-hidden rounded-full bg-ink-700" role="progressbar" aria-valuenow={pct} aria-valuemin={0} aria-valuemax={100} aria-label={label}>
        <div className={`h-full rounded-full transition-all duration-500 ${over ? 'bg-amber-400' : color}`} style={{ width: `${pct}%` }} />
      </div>
    </div>
  )
}

export function Modal({ open, title, onClose, children, wide = false }) {
  useEffect(() => {
    if (!open) return
    const onKey = (e) => e.key === 'Escape' && onClose()
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [open, onClose])
  if (!open) return null
  return (
    <div className="fixed inset-0 z-50 flex items-end justify-center bg-black/60 p-0 sm:items-center sm:p-4" onMouseDown={onClose}>
      <div role="dialog" aria-modal="true" aria-label={title}
        className={`max-h-[92vh] w-full overflow-y-auto rounded-t-2xl border border-ink-700 bg-ink-900 p-5 sm:rounded-2xl ${wide ? 'sm:max-w-2xl' : 'sm:max-w-md'}`}
        onMouseDown={(e) => e.stopPropagation()}>
        <div className="mb-4 flex items-center justify-between">
          <h2 className="font-display text-lg font-semibold">{title}</h2>
          <button onClick={onClose} className="rounded-lg p-1 text-ink-300 hover:bg-ink-700 hover:text-ink-100" aria-label="Close"><X className="h-5 w-5" /></button>
        </div>
        {children}
      </div>
    </div>
  )
}

export function ConfirmationDialog({ open, title, message, confirmLabel = 'Delete', onConfirm, onCancel, loading }) {
  return (
    <Modal open={open} title={title} onClose={onCancel}>
      <p className="text-sm text-ink-300">{message}</p>
      <div className="mt-6 flex justify-end gap-2">
        <Button variant="secondary" onClick={onCancel}>Cancel</Button>
        <Button variant="danger" onClick={onConfirm} loading={loading}>{confirmLabel}</Button>
      </div>
    </Modal>
  )
}

export function Tabs({ value, onChange, options }) {
  return (
    <div className="inline-flex max-w-full flex-wrap gap-1 rounded-2xl border border-ink-700 bg-ink-900 p-1 shadow-sm" role="tablist">
      {options.map((o) => (
        <button key={o.value} type="button" role="tab" aria-selected={value === o.value} onClick={() => onChange(o.value)}
          className={`rounded-xl px-3.5 py-1.5 text-sm font-medium transition-colors ${value === o.value ? 'bg-brand-400 text-white shadow-sm shadow-brand-500/25 dark:text-ink-950' : 'text-ink-300 hover:bg-ink-800 hover:text-ink-100'}`}>
          {o.label}
        </button>
      ))}
    </div>
  )
}
