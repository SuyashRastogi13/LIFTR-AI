import { Card } from './ui'

/** Card with a title row for a chart. Shows `empty` instead of the chart when there's no data. */
export default function ChartCard({ title, subtitle, action, isEmpty, empty, children, className = '' }) {
  return (
    <Card className={className}>
      <div className="mb-4 flex items-start justify-between gap-3">
        <div>
          <h2 className="font-display font-semibold">{title}</h2>
          {subtitle && <p className="text-xs text-ink-400">{subtitle}</p>}
        </div>
        {action}
      </div>
      {isEmpty ? <div className="grid h-48 place-items-center text-center text-sm text-ink-400">{empty}</div> : children}
    </Card>
  )
}
