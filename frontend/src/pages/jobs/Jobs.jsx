import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { Briefcase, LayoutGrid, Plus, Table2 } from 'lucide-react'
import PageHeader from '../../components/ui/PageHeader'
import SearchInput from '../../components/ui/SearchInput'
import Pagination from '../../components/ui/Pagination'
import { SkeletonCards, SkeletonRows } from '../../components/ui/Skeleton'
import { EmptyState, ErrorState } from '../../components/ui/States'
import { StatusBadge } from '../../components/ui/Badge'
import JobCard from '../../components/jobs/JobCard'
import JobForm from '../../components/jobs/JobForm'
import JobActions from '../../components/jobs/JobActions'
import { useAsync } from '../../hooks/useAsync'
import { useDebounce } from '../../hooks/useDebounce'
import { jobsApi } from '../../api/jobs'
import { EMPLOYMENT_TYPES, JOB_STATUSES, humanize, label } from '../../lib/constants'
import { formatDate, formatSalary } from '../../lib/format'
import { safeGet, safeSet } from '../../lib/storage'

const SORTS = [
  ['createdAt,desc', 'Newest first'], ['createdAt,asc', 'Oldest first'], ['title,asc', 'Title A–Z'],
  ['closingDate,asc', 'Closing soon'], ['status,asc', 'Status'],
]

export default function Jobs() {
  const [q, setQ] = useState('')
  const [status, setStatus] = useState('')
  const [department, setDepartment] = useState('')
  const [employmentType, setEmploymentType] = useState('')
  const [sort, setSort] = useState('createdAt,desc')
  const [page, setPage] = useState(0)
  const [view, setView] = useState(() => safeGet('hireflow.jobsView') || 'cards')
  const [editing, setEditing] = useState(null)
  const [formOpen, setFormOpen] = useState(false)
  const dq = useDebounce(q)

  const departments = useAsync(() => jobsApi.departments(), [])
  useEffect(() => setPage(0), [dq, status, department, employmentType, sort])
  const { data, loading, error, reload } = useAsync(
    () => jobsApi.list({ q: dq, status, department, employmentType, sort, page, size: 9 }),
    [dq, status, department, employmentType, sort, page],
  )

  const changeView = (v) => { setView(v); safeSet('hireflow.jobsView', v) }
  const openCreate = () => { setEditing(null); setFormOpen(true) }
  const openEdit = (job) => { setEditing(job); setFormOpen(true) }
  const refresh = () => { reload(); departments.reload() }
  const filtered = q || status || department || employmentType

  return (
    <>
      <PageHeader
        title="Jobs"
        subtitle="Create openings, publish them and track applications."
        actions={<button className="btn-primary" onClick={openCreate}><Plus className="h-4 w-4" />Create job</button>}
      />
      <div className="mb-5 grid gap-3 sm:grid-cols-2 lg:grid-cols-[2fr_repeat(4,1fr)_auto]">
        <SearchInput value={q} onChange={setQ} placeholder="Search title, skills, location" className="sm:col-span-2 lg:col-span-1" />
        <select className="input" value={status} onChange={(e) => setStatus(e.target.value)} aria-label="Filter by status">
          <option value="">All statuses</option>{JOB_STATUSES.map((s) => <option key={s} value={s}>{humanize(s)}</option>)}
        </select>
        <select className="input" value={department} onChange={(e) => setDepartment(e.target.value)} aria-label="Filter by department">
          <option value="">All departments</option>{(departments.data || []).map((d) => <option key={d} value={d}>{d}</option>)}
        </select>
        <select className="input" value={employmentType} onChange={(e) => setEmploymentType(e.target.value)} aria-label="Filter by employment type">
          <option value="">All types</option>{EMPLOYMENT_TYPES.map((t) => <option key={t.value} value={t.value}>{t.label}</option>)}
        </select>
        <select className="input" value={sort} onChange={(e) => setSort(e.target.value)} aria-label="Sort jobs">
          {SORTS.map(([v, l]) => <option key={v} value={v}>{l}</option>)}
        </select>
        <div className="flex gap-1" role="group" aria-label="View">
          <button className={`btn-secondary !px-2.5 ${view === 'cards' ? '!border-royal-500' : ''}`} onClick={() => changeView('cards')} aria-label="Card view" aria-pressed={view === 'cards'}><LayoutGrid className="h-4 w-4" /></button>
          <button className={`btn-secondary !px-2.5 ${view === 'table' ? '!border-royal-500' : ''}`} onClick={() => changeView('table')} aria-label="Table view" aria-pressed={view === 'table'}><Table2 className="h-4 w-4" /></button>
        </div>
      </div>

      {error && <ErrorState message={error} onRetry={reload} />}
      {!error && loading && !data && (view === 'cards' ? <SkeletonCards count={6} /> : <SkeletonRows rows={8} />)}
      {data?.content?.length === 0 && (
        <div className="surface rounded-2xl">
          <EmptyState icon={Briefcase} title={filtered ? 'No jobs match these filters' : 'No jobs yet'} message={filtered ? 'Try clearing a filter or searching for something else.' : 'Create your first job to start collecting applications.'} action={!filtered && <button className="btn-primary" onClick={openCreate}>Create job</button>} />
        </div>
      )}
      {data?.content?.length > 0 && view === 'cards' && (
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
          {data.content.map((j) => <JobCard key={j.id} job={j} onEdit={openEdit} onChanged={refresh} onDeleted={refresh} />)}
        </div>
      )}
      {data?.content?.length > 0 && view === 'table' && (
        <div className="surface scroll-thin overflow-x-auto rounded-2xl shadow-card">
          <table className="w-full min-w-[860px] text-sm">
            <thead><tr className="text-muted border-b hairline text-left text-xs">
              <th className="px-4 py-3 font-semibold">Job</th><th className="px-3 font-semibold">Status</th><th className="px-3 font-semibold">Type</th>
              <th className="px-3 font-semibold">Salary</th><th className="px-3 font-semibold">Closes</th><th className="px-3 text-right font-semibold">Applicants</th><th className="px-3 font-semibold">Actions</th>
            </tr></thead>
            <tbody>
              {data.content.map((j) => (
                <tr key={j.id} className="border-b hairline last:border-0 hover:bg-royal-500/5">
                  <td className="px-4 py-3"><Link to={`/app/jobs/${j.id}`} className="font-semibold hover:text-royal-500">{j.title}</Link><p className="text-muted text-xs">{j.department} · {j.location}</p></td>
                  <td className="px-3"><StatusBadge value={j.status} /></td>
                  <td className="px-3">{label(EMPLOYMENT_TYPES, j.employmentType)}</td>
                  <td className="px-3 whitespace-nowrap">{formatSalary(j)}</td>
                  <td className="px-3 whitespace-nowrap">{formatDate(j.closingDate)}</td>
                  <td className="px-3 text-right tabular-nums">{j.applicationCount}</td>
                  <td className="px-3"><JobActions job={j} compact onEdit={openEdit} onChanged={refresh} onDeleted={refresh} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {data && <Pagination page={data.page} size={data.size} totalPages={data.totalPages} totalElements={data.totalElements} onPage={setPage} />}
      <JobForm open={formOpen} job={editing} onClose={() => setFormOpen(false)} onSaved={refresh} />
    </>
  )
}
