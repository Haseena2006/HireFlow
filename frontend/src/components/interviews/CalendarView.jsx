import { useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { ChevronLeft, ChevronRight, Plus } from 'lucide-react'
import { Skeleton } from '../ui/Skeleton'
import { ErrorState } from '../ui/States'
import { useAsync } from '../../hooks/useAsync'
import { interviewsApi } from '../../api/interviews'
import { formatTime, toIsoDate } from '../../lib/format'

const DOW = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun']
const startOfWeek = (d) => { const x = new Date(d.getFullYear(), d.getMonth(), d.getDate()); x.setDate(x.getDate() - ((x.getDay() + 6) % 7)); return x }
const addDays = (d, n) => { const x = new Date(d); x.setDate(x.getDate() + n); return x }
const TONE = {
  SCHEDULED: 'border-volt-500 bg-volt-500/15',
  COMPLETED: 'border-emerald-500 bg-emerald-500/15',
  CANCELLED: 'border-red-500/60 bg-red-500/10 line-through opacity-60',
}

/** Month / week calendar fed by GET /interviews/calendar. Clicking an empty day calls onDayClick(isoDate). */
export default function CalendarView({ canSchedule, onDayClick, refreshKey }) {
  const [mode, setMode] = useState('month')
  const [cursor, setCursor] = useState(() => new Date())

  const { days, from, to, title } = useMemo(() => {
    if (mode === 'week') {
      const s = startOfWeek(cursor)
      const ds = Array.from({ length: 7 }, (_, i) => addDays(s, i))
      return { days: ds, from: toIsoDate(ds[0]), to: toIsoDate(ds[6]), title: `${ds[0].toLocaleDateString('en-IN', { day: 'numeric', month: 'short' })} – ${ds[6].toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' })}` }
    }
    const first = new Date(cursor.getFullYear(), cursor.getMonth(), 1)
    const s = startOfWeek(first)
    const ds = Array.from({ length: 42 }, (_, i) => addDays(s, i))
    return { days: ds, from: toIsoDate(ds[0]), to: toIsoDate(ds[41]), title: first.toLocaleDateString('en-IN', { month: 'long', year: 'numeric' }) }
  }, [mode, cursor])

  const { data, loading, error, reload } = useAsync(() => interviewsApi.calendar(from, to), [from, to, refreshKey])
  const byDay = useMemo(() => {
    const m = {}
    ;(data || []).forEach((i) => { (m[i.interviewDate] ||= []).push(i) })
    Object.values(m).forEach((l) => l.sort((a, b) => a.startTime.localeCompare(b.startTime)))
    return m
  }, [data])

  const step = (dir) => setCursor((c) => (mode === 'week' ? addDays(c, 7 * dir) : new Date(c.getFullYear(), c.getMonth() + dir, 1)))
  const today = toIsoDate(new Date())

  return (
    <div className="surface rounded-2xl p-4 shadow-card">
      <div className="mb-4 flex flex-wrap items-center gap-2">
        <h2 className="font-display mr-2 text-xl font-bold">{title}</h2>
        <button className="btn-secondary !px-2" onClick={() => step(-1)} aria-label="Previous"><ChevronLeft className="h-4 w-4" /></button>
        <button className="btn-secondary !px-2" onClick={() => step(1)} aria-label="Next"><ChevronRight className="h-4 w-4" /></button>
        <button className="btn-secondary" onClick={() => setCursor(new Date())}>Today</button>
        <div className="ml-auto flex gap-1" role="group" aria-label="Calendar mode">
          {['month', 'week'].map((m) => <button key={m} className={`btn-secondary capitalize ${mode === m ? '!border-royal-500' : ''}`} aria-pressed={mode === m} onClick={() => setMode(m)}>{m}</button>)}
        </div>
      </div>
      {error && <ErrorState message={error} onRetry={reload} />}
      {loading && !data && <Skeleton className="h-96" />}
      {(data || !loading) && !error && (
        <div className="scroll-thin overflow-x-auto">
          <div className="min-w-[720px]">
            <div className="text-muted grid grid-cols-7 gap-px pb-1 text-center text-xs font-semibold">{DOW.map((d) => <div key={d}>{d}</div>)}</div>
            <div className="grid grid-cols-7 gap-px overflow-hidden rounded-xl border hairline" style={{ background: 'var(--border)' }} data-testid="calendar-grid">
              {days.map((d) => {
                const iso = toIsoDate(d)
                const items = byDay[iso] || []
                const outside = mode === 'month' && d.getMonth() !== cursor.getMonth()
                return (
                  <div key={iso} className={`group relative p-1.5 ${mode === 'week' ? 'min-h-[18rem]' : 'min-h-[6.5rem]'} ${outside ? 'opacity-50' : ''}`} style={{ background: 'var(--surface)' }}>
                    <div className="mb-1 flex items-center justify-between">
                      <span className={`grid h-6 w-6 place-items-center rounded-full text-xs font-semibold ${iso === today ? 'bg-gradient-to-br from-royal-500 to-volt-500 text-white' : ''}`}>{d.getDate()}</span>
                      {canSchedule && <button className="text-muted rounded p-0.5 opacity-0 transition hover:text-royal-500 focus:opacity-100 group-hover:opacity-100" onClick={() => onDayClick(iso)} aria-label={`Schedule interview on ${iso}`}><Plus className="h-3.5 w-3.5" /></button>}
                    </div>
                    <div className="space-y-1">
                      {items.slice(0, mode === 'week' ? 20 : 3).map((i) => (
                        <Link key={i.id} to={`/app/interviews/${i.id}`} className={`block truncate rounded border-l-2 px-1.5 py-0.5 text-[11px] leading-tight ${TONE[i.status]}`} title={`${i.candidate?.fullName} · ${i.interviewer?.fullName}`}>
                          <span className="font-semibold">{formatTime(i.startTime)}</span> {i.candidate?.fullName}
                        </Link>
                      ))}
                      {items.length > 3 && mode === 'month' && <p className="text-muted px-1 text-[11px]">+{items.length - 3} more</p>}
                    </div>
                  </div>
                )
              })}
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
