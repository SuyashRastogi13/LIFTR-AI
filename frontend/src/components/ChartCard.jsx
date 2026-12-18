import { Card, CardTitle } from './ui'

/**
 * Card with a title row for a chart. Shows `empty` instead of the chart when there's no data.
 * `icon` and `tone` add a 3D icon tile and a matching coloured top strip.
 */
export default function ChartCard({ title, subtitle, icon, tone, action, isEmpty, empty, children, className = '' }) {
  return (
    <Card className={className} accent={tone}>
      <CardTitle icon={icon} tone={tone} title={title} subtitle={subtitle} action={action} />
      {isEmpty ? <div className="grid h-48 place-items-center text-center text-sm text-ink-400">{empty}</div> : children}
    </Card>
  )
}
