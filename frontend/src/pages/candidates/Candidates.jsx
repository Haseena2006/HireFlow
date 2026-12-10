import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { FileText, Plus, Users } from 'lucide-react'
import PageHeader from '../../components/ui/PageHeader'
import SearchInput from '../../components/ui/SearchInput'
import Pagination from '../../components/ui/Pagination'
import { SkeletonRows } from '../../components/ui/Skeleton'
import { EmptyState, ErrorState } from '../../components/ui/States'
import { Badge, StageBadge } from '../../components/ui/Badge'
import Avatar from '../../components/ui/Avatar'
import CandidateForm from '../../components/candidates/CandidateForm'
import { useAsync } from '../../hooks/useAsync'
import { useDebounce } from '../../hooks/useDebounce'
import { candidatesApi } from '../../api/candidates'
import { jobsApi } from '../../api/jobs'
import { stagesApi } from '../../api/stages'
import { formatDate } from '../../lib/format'

const SORTS = [
  ['createdAt,desc', 'Newest first'], ['createdAt,asc', 'Oldest first'], ['fullName,asc', 'Name A–Z'],
  ['experienceYears,desc', 'Most experience'], ['location,asc', 'Location'],
]

export default function Candidates() {
  const [q, setQ] = useState('')
  const [stage, setStage] = useState('')
  const [jobId, setJobId] = useState('')
  const [location, setLocation] = useState('')
  const [sort, setSort] = useState('createdAt,desc')
  const [page, setPage] = useState(0)
  const [formOpen, setFormOpen] = useState(false)
  const dq = useDebounce(q)
  const dloc = useDebounce(location)

  const stages = useAsync(() => stagesApi.list(), [])
  const jobs = useAsync(() => jobsApi.options(), [])
  useEffect(() => setPage(0), [dq, stage, jobId, dloc, sort])
  const { data, loading, error, reload } = useAsync(
    () => candidatesApi.list({ q: dq, stage, jobId, location: dloc, sort, page, size: 10 }),
    [dq, stage, jobId, dloc, sort, page],
  )
  const filtered = q || stage || jobId || location

  return (
    <>
      <PageHeader title="Candidates" subtitle="Everyone who has applied or been added to your talent pool."
        actions={<button className="btn-primary" onClick={() => setFormOpen(true)}><Plus className="h-4 w-4" />Add candidate</button>} />
      <div className="mb-5 grid gap-3 sm:grid-cols-2 lg:grid-cols-[2fr_repeat(4,1fr)]">
        <SearchInput value={q} onChange={setQ} placeholder="Search name, email or skills" className="sm:col-span-2 lg:col-span-1" />
        <select className="input" value={stage} onChange={(e) => setStage(e.target.value)} aria-label="Filter by stage">
          <option value="">All stages</option>{(stages.data || []).map((s) => <option key={s.code} value={s.code}>{s.name}</option>)}
        </select>
        <select className="input" value={jobId} onChange={(e) => setJobId(e.target.value)} aria-label="Filter by job">
          <option value="">All jobs</option>{(jobs.data || []).map((j) => <option key={j.id} value={j.id}>{j.title}</option>)}
        </select>
        <input className="input" placeholder="Location" aria-label="Filter by location" value={location} onChange={(e) => setLocation(e.target.value)} />
        <select className="input" value={sort} onChange={(e) => setSort(e.target.value)} aria-label="Sort candidates">
          {SORTS.map(([v, l]) => <option key={v} value={v}>{l}</option>)}
        </select>
      </div>

      <div className="surface rounded-2xl shadow-card">
        {error && <ErrorState message={error} onRetry={reload} />}
        {!error && loading && !data && <div className="p-4"><SkeletonRows rows={8} /></div>}
        {data?.content?.length === 0 && (
          <EmptyState icon={Users} title={filtered ? 'No candidates match these filters' : 'No candidates yet'}
            message={filtered ? 'Try clearing a filter.' : 'Add a candidate to start building your pipeline.'}
            action={!filtered && <button className="btn-primary" onClick={() => setFormOpen(true)}>Add candidate</button>} />
        )}
        {data?.content?.length > 0 && (
          <div className="scroll-thin overflow-x-auto">
            <table className="w-full min-w-[820px] text-sm">
              <thead><tr className="text-muted border-b hairline text-left text-xs">
                <th className="px-4 py-3 font-semibold">Candidate</th><th className="px-3 font-semibold">Applied for</th><th className="px-3 font-semibold">Stage</th>
                <th className="px-3 font-semibold">Skills</th><th className="px-3 font-semibold">Experience</th><th className="px-3 font-semibold">Applied</th>
              </tr></thead>
              <tbody>
                {data.content.map((c) => (
                  <tr key={c.id} className="border-b hairline last:border-0 hover:bg-royal-500/5">
                    <td className="px-4 py-3">
                      <Link to={`/app/candidates/${c.id}`} className="flex items-center gap-3">
                        <Avatar name={c.fullName} />
                        <span className="min-w-0"><span className="flex items-center gap-1.5 font-semibold">{c.fullName}{c.hasResume && <FileText className="h-3.5 w-3.5 text-royal-400" aria-label="Has resume" />}</span><span className="text-muted block truncate text-xs">{c.email}</span></span>
                      </Link>
                    </td>
                    <td className="px-3">{c.currentApplication?.jobTitle || <span className="text-muted">—</span>}{c.applicationCount > 1 && <span className="text-muted ml-1 text-xs">+{c.applicationCount - 1}</span>}</td>
                    <td className="px-3">{c.currentApplication ? <StageBadge stage={c.currentApplication.stage} /> : <span className="text-muted">—</span>}</td>
                    <td className="px-3"><div className="flex flex-wrap gap-1">{(c.skills || []).slice(0, 3).map((s) => <Badge key={s}>{s}</Badge>)}</div></td>
                    <td className="px-3 whitespace-nowrap">{c.experienceYears} yrs</td>
                    <td className="px-3 whitespace-nowrap">{formatDate(c.currentApplication?.appliedAt || c.createdAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
      {data && <Pagination page={data.page} size={data.size} totalPages={data.totalPages} totalElements={data.totalElements} onPage={setPage} />}
      <CandidateForm open={formOpen} onClose={() => setFormOpen(false)} onSaved={reload} />
    </>
  )
}
