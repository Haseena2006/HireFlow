export default function ChartCard({ title, subtitle, children, className = '', empty }) {
  return (
    <section className={`surface rounded-2xl p-5 shadow-card ${className}`}>
      <h3 className="text-base font-bold">{title}</h3>
      {subtitle && <p className="text-muted mt-0.5 text-xs">{subtitle}</p>}
      <div className="mt-4">
        {empty ? <p className="text-muted grid h-48 place-items-center text-sm">{empty}</p> : children}
      </div>
    </section>
  )
}

export const AXIS = { stroke: 'var(--muted)', fontSize: 12, tickLine: false, axisLine: false }
export const GRID = { stroke: 'var(--border)', strokeDasharray: '3 3', vertical: false }

export function ChartTooltip({ active, payload, label, formatter }) {
  if (!active || !payload?.length) return null
  return (
    <div className="surface rounded-lg px-3 py-2 text-xs shadow-xl">
      {label != null && <p className="mb-1 font-semibold">{label}</p>}
      {payload.map((p) => (
        <p key={p.dataKey || p.name} className="flex items-center gap-2">
          <span className="h-2 w-2 rounded-full" style={{ background: p.color || p.payload?.color || p.fill }} />
          <span className="text-muted">{p.name}</span>
          <span className="ml-auto font-bold tabular-nums">{formatter ? formatter(p.value, p) : p.value}</span>
        </p>
      ))}
    </div>
  )
}
