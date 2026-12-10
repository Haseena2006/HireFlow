import { useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Briefcase, Search, User } from 'lucide-react'
import { searchApi } from '../../api/analytics'
import { useDebounce } from '../../hooks/useDebounce'
import { StatusBadge } from '../ui/Badge'

export default function GlobalSearch() {
  const [q, setQ] = useState('')
  const [open, setOpen] = useState(false)
  const [res, setRes] = useState(null)
  const [loading, setLoading] = useState(false)
  const debounced = useDebounce(q, 300)
  const ref = useRef(null)
  const navigate = useNavigate()

  useEffect(() => {
    if (debounced.trim().length < 2) { setRes(null); return }
    let cancelled = false
    setLoading(true)
    searchApi.search(debounced.trim())
      .then((r) => !cancelled && setRes(r))
      .catch(() => !cancelled && setRes({ candidates: [], jobs: [] }))
      .finally(() => !cancelled && setLoading(false))
    return () => { cancelled = true }
  }, [debounced])

  useEffect(() => {
    const onDoc = (e) => ref.current && !ref.current.contains(e.target) && setOpen(false)
    document.addEventListener('mousedown', onDoc)
    return () => document.removeEventListener('mousedown', onDoc)
  }, [])

  const go = (path) => { setOpen(false); setQ(''); setRes(null); navigate(path) }
  const empty = res && !res.candidates?.length && !res.jobs?.length

  return (
    <div className="relative w-full max-w-md" ref={ref}>
      <Search className="text-muted pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2" />
      <input
        className="input !rounded-xl !pl-9"
        placeholder="Search candidates and jobs…"
        aria-label="Global search"
        value={q}
        onChange={(e) => { setQ(e.target.value); setOpen(true) }}
        onFocus={() => setOpen(true)}
      />
      {open && q.trim().length >= 2 && (
        <div className="surface absolute left-0 right-0 z-50 mt-2 max-h-96 overflow-y-auto rounded-2xl p-2 shadow-2xl" role="listbox">
          {loading && !res && <p className="text-muted p-3 text-sm">Searching…</p>}
          {empty && <p className="text-muted p-3 text-sm">No matches for “{q}”.</p>}
          {res?.candidates?.length > 0 && <p className="text-muted px-3 pt-2 text-xs font-semibold">Candidates</p>}
          {res?.candidates?.map((c) => (
            <button key={`c${c.id}`} onClick={() => go(`/app/candidates/${c.id}`)} className="flex w-full items-center gap-3 rounded-lg px-3 py-2 text-left hover:bg-royal-500/10">
              <User className="h-4 w-4 text-royal-400" />
              <span className="min-w-0 flex-1"><span className="block truncate text-sm font-semibold">{c.fullName}</span><span className="text-muted block truncate text-xs">{c.subtitle || c.email}</span></span>
            </button>
          ))}
          {res?.jobs?.length > 0 && <p className="text-muted px-3 pt-2 text-xs font-semibold">Jobs</p>}
          {res?.jobs?.map((j) => (
            <button key={`j${j.id}`} onClick={() => go(`/app/jobs/${j.id}`)} className="flex w-full items-center gap-3 rounded-lg px-3 py-2 text-left hover:bg-royal-500/10">
              <Briefcase className="h-4 w-4 text-volt-500" />
              <span className="min-w-0 flex-1"><span className="block truncate text-sm font-semibold">{j.title}</span><span className="text-muted block truncate text-xs">{j.subtitle}</span></span>
              <StatusBadge value={j.status} />
            </button>
          ))}
        </div>
      )}
    </div>
  )
}
