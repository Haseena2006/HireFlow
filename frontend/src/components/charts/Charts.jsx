import {
  Area, AreaChart, Bar, BarChart, CartesianGrid, Cell, ComposedChart, Line, Pie, PieChart, ResponsiveContainer, Tooltip, XAxis, YAxis,
} from 'recharts'
import { AXIS, GRID, ChartTooltip } from './ChartCard'
import { humanize } from '../../lib/constants'

const PURPLE = '#7a57ff'
const BLUE = '#2d7bff'
const H = 260

const shortDate = (d) => {
  const dt = new Date(`${d}T00:00:00`)
  return dt.toLocaleDateString('en-IN', { day: '2-digit', month: 'short' })
}
const shortMonth = (m) => {
  const dt = new Date(`${m}-01T00:00:00`)
  return dt.toLocaleDateString('en-IN', { month: 'short', year: '2-digit' })
}
const trunc = (s, n = 18) => (s && s.length > n ? `${s.slice(0, n - 1)}…` : s)

export function ApplicationsOverTimeChart({ data = [] }) {
  return (
    <ResponsiveContainer width="100%" height={H}>
      <AreaChart data={data} margin={{ left: -18, right: 8, top: 8 }}>
        <defs>
          <linearGradient id="gApps" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor={PURPLE} stopOpacity={0.55} />
            <stop offset="100%" stopColor={BLUE} stopOpacity={0.02} />
          </linearGradient>
        </defs>
        <CartesianGrid {...GRID} />
        <XAxis dataKey="date" {...AXIS} tickFormatter={shortDate} minTickGap={28} />
        <YAxis {...AXIS} allowDecimals={false} />
        <Tooltip content={<ChartTooltip />} labelFormatter={shortDate} />
        <Area type="monotone" dataKey="count" name="Applications" stroke={PURPLE} strokeWidth={2.5} fill="url(#gApps)" />
      </AreaChart>
    </ResponsiveContainer>
  )
}

export function StageDonut({ data = [] }) {
  const total = data.reduce((a, d) => a + d.count, 0)
  return (
    <div className="grid items-center gap-4 sm:grid-cols-[minmax(0,1fr)_auto]">
      <div className="relative">
        <ResponsiveContainer width="100%" height={H}>
          <PieChart>
            <Pie data={data} dataKey="count" nameKey="name" innerRadius={68} outerRadius={100} paddingAngle={2} stroke="none">
              {data.map((d) => <Cell key={d.stage} fill={d.color} />)}
            </Pie>
            <Tooltip content={<ChartTooltip />} />
          </PieChart>
        </ResponsiveContainer>
        <div className="pointer-events-none absolute inset-0 grid place-items-center text-center">
          <div><p className="font-display text-3xl font-extrabold">{total}</p><p className="text-muted text-xs">applications</p></div>
        </div>
      </div>
      <ul className="grid grid-cols-2 gap-x-4 gap-y-1.5 text-sm sm:grid-cols-1">
        {data.map((d) => (
          <li key={d.stage} className="flex items-center gap-2">
            <span className="h-2.5 w-2.5 rounded-full" style={{ background: d.color }} />
            <span className="text-muted">{d.name}</span>
            <span className="ml-auto font-bold tabular-nums">{d.count}</span>
          </li>
        ))}
      </ul>
    </div>
  )
}

export function ApplicationsByJobChart({ data = [] }) {
  return (
    <ResponsiveContainer width="100%" height={Math.max(H, data.length * 34)}>
      <BarChart data={data} layout="vertical" margin={{ left: 8, right: 16 }}>
        <CartesianGrid {...GRID} horizontal={false} vertical />
        <XAxis type="number" {...AXIS} allowDecimals={false} />
        <YAxis type="category" dataKey="title" width={130} {...AXIS} tickFormatter={(t) => trunc(t, 20)} />
        <Tooltip content={<ChartTooltip />} cursor={{ fill: 'rgba(122,87,255,0.08)' }} />
        <Bar dataKey="count" name="Applications" fill={BLUE} radius={[0, 6, 6, 0]} barSize={16} />
      </BarChart>
    </ResponsiveContainer>
  )
}

export function HiringTrendsChart({ data = [] }) {
  return (
    <ResponsiveContainer width="100%" height={H}>
      <ComposedChart data={data} margin={{ left: -18, right: 8, top: 8 }}>
        <CartesianGrid {...GRID} />
        <XAxis dataKey="month" {...AXIS} tickFormatter={shortMonth} />
        <YAxis {...AXIS} allowDecimals={false} />
        <Tooltip content={<ChartTooltip />} labelFormatter={shortMonth} cursor={{ fill: 'rgba(122,87,255,0.08)' }} />
        <Bar dataKey="applications" name="Applications" fill={PURPLE} fillOpacity={0.55} radius={[6, 6, 0, 0]} barSize={22} />
        <Line type="monotone" dataKey="hires" name="Hires" stroke="#22c55e" strokeWidth={3} dot={{ r: 3 }} />
      </ComposedChart>
    </ResponsiveContainer>
  )
}

const STATUS_COLORS = { SCHEDULED: BLUE, COMPLETED: '#22c55e', CANCELLED: '#ef4444' }
const JOB_STATUS_COLORS = { DRAFT: '#64748b', PUBLISHED: '#22c55e', PAUSED: '#f59e0b', CLOSED: '#ef4444' }
const REC_COLORS = { STRONG_YES: '#22c55e', YES: '#14b8a6', MAYBE: '#f59e0b', NO: '#ef4444' }

export function JobsByStatusChart({ data = [] }) {
  const items = data.map((d) => ({ ...d, name: humanize(d.status), color: JOB_STATUS_COLORS[d.status] || '#64748b' }))
  return (
    <ResponsiveContainer width="100%" height={H}>
      <BarChart data={items} margin={{ left: -18, right: 8, top: 8 }}>
        <CartesianGrid {...GRID} />
        <XAxis dataKey="name" {...AXIS} />
        <YAxis {...AXIS} allowDecimals={false} />
        <Tooltip content={<ChartTooltip />} cursor={{ fill: 'rgba(122,87,255,0.08)' }} />
        <Bar dataKey="count" name="Jobs" radius={[6, 6, 0, 0]} barSize={40}>
          {items.map((d) => <Cell key={d.status} fill={d.color} />)}
        </Bar>
      </BarChart>
    </ResponsiveContainer>
  )
}

export function InterviewOutcomesChart({ outcomes }) {
  const byStatus = (outcomes?.byStatus || []).map((d) => ({ ...d, name: humanize(d.status), color: STATUS_COLORS[d.status] || '#64748b' }))
  const byRec = (outcomes?.byRecommendation || []).map((d) => ({ ...d, name: humanize(d.recommendation), color: REC_COLORS[d.recommendation] || '#64748b' }))
  return (
    <div className="grid gap-6 sm:grid-cols-2">
      <div>
        <p className="text-muted mb-2 text-xs font-semibold">By status</p>
        <ResponsiveContainer width="100%" height={200}>
          <BarChart data={byStatus} margin={{ left: -24 }}>
            <CartesianGrid {...GRID} />
            <XAxis dataKey="name" {...AXIS} />
            <YAxis {...AXIS} allowDecimals={false} />
            <Tooltip content={<ChartTooltip />} cursor={{ fill: 'rgba(122,87,255,0.08)' }} />
            <Bar dataKey="count" name="Interviews" radius={[6, 6, 0, 0]} barSize={34}>
              {byStatus.map((d) => <Cell key={d.status} fill={d.color} />)}
            </Bar>
          </BarChart>
        </ResponsiveContainer>
      </div>
      <div>
        <p className="text-muted mb-2 text-xs font-semibold">
          Recommendations{outcomes?.averageRating != null && <> · average rating {Number(outcomes.averageRating).toFixed(1)} / 5</>}
        </p>
        <ResponsiveContainer width="100%" height={200}>
          <BarChart data={byRec} margin={{ left: -24 }}>
            <CartesianGrid {...GRID} />
            <XAxis dataKey="name" {...AXIS} />
            <YAxis {...AXIS} allowDecimals={false} />
            <Tooltip content={<ChartTooltip />} cursor={{ fill: 'rgba(122,87,255,0.08)' }} />
            <Bar dataKey="count" name="Feedback" radius={[6, 6, 0, 0]} barSize={34}>
              {byRec.map((d) => <Cell key={d.recommendation} fill={d.color} />)}
            </Bar>
          </BarChart>
        </ResponsiveContainer>
      </div>
    </div>
  )
}

export function FunnelChart({ data = [] }) {
  const max = Math.max(1, ...data.map((d) => d.count))
  return (
    <ul className="space-y-2.5" aria-label="Recruitment funnel">
      {data.map((d, i) => {
        const pct = (d.count / max) * 100
        const prev = i > 0 ? data[i - 1].count : null
        const conv = prev ? Math.round((d.count / prev) * 100) : null
        return (
          <li key={d.stage} className="grid grid-cols-[6.5rem_1fr_auto] items-center gap-3 text-sm">
            <span className="text-muted truncate">{d.name}</span>
            <div className="h-7 overflow-hidden rounded-lg bg-royal-500/10">
              <div className="h-full rounded-lg bg-gradient-to-r from-royal-500 to-volt-500 transition-all duration-700" style={{ width: `${Math.max(pct, d.count ? 3 : 0)}%` }} />
            </div>
            <span className="w-16 text-right font-bold tabular-nums">{d.count}{conv != null && <span className="text-muted ml-1 text-xs font-medium">{conv}%</span>}</span>
          </li>
        )
      })}
    </ul>
  )
}
