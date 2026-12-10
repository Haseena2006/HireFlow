import { useState } from 'react'
import { Link } from 'react-router-dom'
import { CalendarPlus, ChevronDown } from 'lucide-react'
import { StageBadge } from '../ui/Badge'
import { Skeleton } from '../ui/Skeleton'
import { ErrorState } from '../ui/States'
import { useAsync } from '../../hooks/useAsync'
import { applicationsApi } from '../../api/applications'
import { useToast } from '../../context/ToastContext'
import { errorMessage } from '../../lib/errors'
import { formatDate, formatDateTime, formatDuration } from '../../lib/format'

function History({ applicationId, refreshKey }) {
  const { data, loading, error, reload } = useAsync(() => applicationsApi.history(applicationId), [applicationId, refreshKey])
  if (loading && !data) return <Skeleton className="h-20" />
  if (error) return <ErrorState message={error} onRetry={reload} />
  return (
    <ol className="relative ml-2 space-y-4 border-l hairline pl-5">
      {data.map((h) => (
        <li key={h.id} className="relative">
          <span className="absolute -left-[1.65rem] top-1.5 h-2.5 w-2.5 rounded-full ring-4 ring-[var(--surface)]" style={{ background: h.toStage.color }} />
          <div className="flex flex-wrap items-center gap-2">
            <StageBadge stage={h.toStage} />
            {h.fromStage && <span className="text-muted text-xs">from {h.fromStage.name}</span>}
            <span className="text-muted ml-auto text-xs" title="Time spent in this stage">
              {h.exitedAt ? `${formatDuration(h.durationSeconds)} in stage` : `${formatDuration(h.durationSeconds)} so far`}
            </span>
          </div>
          <p className="text-muted mt-1 text-xs">{formatDateTime(h.enteredAt)}{h.changedBy && <> · by {h.changedBy.fullName}</>}</p>
          {h.comment && <p className="mt-1 text-sm">“{h.comment}”</p>}
        </li>
      ))}
    </ol>
  )
}

/** One expandable card per application, with stage history and a stage mover (staff only). */
export default function ApplicationTimeline({ applications, stages, canManage, onChanged, onSchedule }) {
  const toast = useToast()
  const [open, setOpen] = useState(() => applications[0]?.id ?? null)
  const [keys, setKeys] = useState({})

  const move = async (app, stage) => {
    if (!stage || stage === app.stage.code) return
    try {
      await applicationsApi.moveStage(app.id, stage)
      toast.success('Stage updated')
      setKeys((k) => ({ ...k, [app.id]: (k[app.id] || 0) + 1 }))
      onChanged?.()
    } catch (e) { toast.error(errorMessage(e)) }
  }

  if (!applications.length) return <p className="text-muted py-8 text-center text-sm">This candidate has not applied for a job yet.</p>
  return (
    <div className="space-y-3">
      {applications.map((a) => (
        <div key={a.id} className="surface-2 rounded-xl border hairline">
          <button className="flex w-full items-center gap-3 px-4 py-3 text-left" onClick={() => setOpen(open === a.id ? null : a.id)} aria-expanded={open === a.id}>
            <div className="min-w-0 flex-1">
              <p className="truncate font-semibold">{a.job.title}</p>
              <p className="text-muted text-xs">Applied {formatDate(a.appliedAt)} · {formatDuration(a.secondsInStage)} in current stage</p>
            </div>
            <StageBadge stage={a.stage} />
            <ChevronDown className={`h-4 w-4 transition ${open === a.id ? 'rotate-180' : ''}`} />
          </button>
          {open === a.id && (
            <div className="space-y-4 border-t hairline px-4 py-4">
              {canManage && (
                <div className="flex flex-wrap items-center gap-2">
                  <label className="text-muted text-xs font-semibold" htmlFor={`mv-${a.id}`}>Move to</label>
                  <select id={`mv-${a.id}`} className="input !w-auto" value={a.stage.code} onChange={(e) => move(a, e.target.value)}>
                    {stages.filter((s) => s.active || s.code === a.stage.code).map((s) => <option key={s.code} value={s.code}>{s.name}</option>)}
                  </select>
                  <button className="btn-secondary ml-auto" onClick={() => onSchedule(a)}><CalendarPlus className="h-4 w-4" />Schedule interview</button>
                  <Link to={`/app/jobs/${a.job.id}`} className="btn-ghost">View job</Link>
                </div>
              )}
              <History applicationId={a.id} refreshKey={keys[a.id] || 0} />
            </div>
          )}
        </div>
      ))}
    </div>
  )
}
