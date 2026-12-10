import { useEffect, useState } from 'react'
import { Search } from 'lucide-react'
import { applicationsApi } from '../../api/applications'
import { useDebounce } from '../../hooks/useDebounce'
import { StageBadge } from '../ui/Badge'

/** Search applications by candidate name / job and pick one. */
export default function ApplicationPicker({ value, onChange }) {
  const [q, setQ] = useState('')
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(false)
  const dq = useDebounce(q, 300)

  useEffect(() => {
    let cancelled = false
    setLoading(true)
    applicationsApi.list({ q: dq, size: 8, sort: 'appliedAt,desc' })
      .then((p) => !cancelled && setItems(p.content.filter((a) => !['REJECTED', 'HIRED'].includes(a.stage.code))))
      .catch(() => !cancelled && setItems([]))
      .finally(() => !cancelled && setLoading(false))
    return () => { cancelled = true }
  }, [dq])

  if (value) {
    return (
      <div className="surface-2 flex items-center justify-between rounded-lg border hairline px-3 py-2">
        <div className="text-sm"><p className="font-semibold">{value.candidate.fullName}</p><p className="text-muted text-xs">{value.job.title}</p></div>
        <button type="button" className="btn-ghost !py-1 !text-xs" onClick={() => onChange(null)}>Change</button>
      </div>
    )
  }
  return (
    <div>
      <div className="relative">
        <Search className="text-muted pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2" />
        <input className="input !pl-9" placeholder="Search candidate or job" value={q} onChange={(e) => setQ(e.target.value)} aria-label="Search applications" />
      </div>
      <ul className="scroll-thin mt-2 max-h-44 overflow-y-auto rounded-lg border hairline">
        {loading && <li className="text-muted px-3 py-2 text-sm">Searching…</li>}
        {!loading && items.length === 0 && <li className="text-muted px-3 py-2 text-sm">No open applications found.</li>}
        {items.map((a) => (
          <li key={a.id}>
            <button type="button" className="flex w-full items-center justify-between gap-2 px-3 py-2 text-left hover:bg-royal-500/10" onClick={() => onChange(a)}>
              <span className="min-w-0"><span className="block truncate text-sm font-semibold">{a.candidate.fullName}</span><span className="text-muted block truncate text-xs">{a.job.title}</span></span>
              <StageBadge stage={a.stage} />
            </button>
          </li>
        ))}
      </ul>
    </div>
  )
}
