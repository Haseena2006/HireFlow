import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { FileText, Users } from 'lucide-react'
import PageHeader from '../../components/ui/PageHeader'
import SearchInput from '../../components/ui/SearchInput'
import Pagination from '../../components/ui/Pagination'
import { SkeletonRows } from '../../components/ui/Skeleton'
import { EmptyState, ErrorState } from '../../components/ui/States'
import { StageBadge } from '../../components/ui/Badge'
import Avatar from '../../components/ui/Avatar'
import { useAsync } from '../../hooks/useAsync'
import { useDebounce } from '../../hooks/useDebounce'
import { applicationsApi } from '../../api/applications'
import { jobsApi } from '../../api/jobs'
import { stagesApi } from '../../api/stages'
import { useToast } from '../../context/ToastContext'
import { errorMessage } from '../../lib/errors'
import { formatDate, formatDuration } from '../../lib/format'
import { humanize } from '../../lib/constants'

const SORTS = [
  ['appliedAt,desc', 'Newest first'],
  ['appliedAt,asc', 'Oldest first'],
  ['stageEnteredAt,desc', 'Stage entered (newest first)'],
  ['stageEnteredAt,asc', 'Stage entered (oldest first)'],
]

export default function Applications() {
  const toast = useToast()
  const [q, setQ] = useState('')
  const [stage, setStage] = useState('')
  const [jobId, setJobId] = useState('')
  const [sort, setSort] = useState('appliedAt,desc')
  const [page, setPage] = useState(0)
  const dq = useDebounce(q)

  useEffect(() => setPage(0), [dq, stage, jobId, sort])

  const stages = useAsync(() => stagesApi.list(), [])
  const jobs = useAsync(() => jobsApi.options(), [])
  const { data, loading, error, reload } = useAsync(
    () => applicationsApi.list({ q: dq, stage, jobId, sort, page, size: 10 }),
    [dq, stage, jobId, sort, page],
  )
  const filtered = q || stage || jobId

  const move = async (app, code) => {
    if (!code || code === app.stage.code) return
    try {
      await applicationsApi.moveStage(app.id, code)
      toast.success('Stage updated')
      reload()
    } catch (e) {
      toast.error(errorMessage(e))
    }
  }

  return (
    <>
      <PageHeader
        title="Applications"
        subtitle="Track every application across your open jobs."
        actions={
          <SearchInput value={q} onChange={setQ} placeholder="Search candidate or job" className="w-80" />
        }
      />
      <div className="mb-5 grid gap-3 sm:grid-cols-2 lg:grid-cols-[2fr_repeat(4,1fr)]">
        <select className="input" value={stage} onChange={(e) => setStage(e.target.value)} aria-label="Filter by stage">
          <option value="">All stages</option>
          {(stages.data || []).filter((s) => s.active).map((s) => (
            <option key={s.code} value={s.code}>{s.name}</option>
          ))}
        </select>
        <select className="input" value={jobId} onChange={(e) => setJobId(e.target.value)} aria-label="Filter by job">
          <option value="">All jobs</option>
          {(jobs.data || []).map((j) => <option key={j.id} value={j.id}>{j.title}</option>)}
        </select>
        <select className="input" value={sort} onChange={(e) => setSort(e.target.value)} aria-label="Sort applications">
          {SORTS.map(([v, l]) => <option key={v} value={v}>{l}</option>)}
        </select>
      </div>

      <div className="surface rounded-2xl shadow-card">
        {error && <ErrorState message={error} onRetry={reload} />}
        {!error && loading && !data && <div className="p-4"><SkeletonRows rows={8} /></div>}
        {data?.content?.length === 0 && (
          <EmptyState
            icon={Users}
            title={filtered ? 'No applications match these filters' : 'No applications yet'}
            message={filtered ? 'Try clearing a filter.' : 'Applications appear here as candidates apply to your jobs.'}
          />
        )}
        {data?.content?.length > 0 && (
          <div className="scroll-thin overflow-x-auto">
            <table className="w-full min-w-[900px] text-sm">
              <thead>
                <tr className="text-muted border-b hairline text-left text-xs">
                  <th className="px-4 py-3 font-semibold">Candidate</th>
                  <th className="px-3 font-semibold">Job</th>
                  <th className="px-3 font-semibold">Stage</th>
                  <th className="px-3 font-semibold">Recruiter</th>
                  <th className="px-3 font-semibold">Applied</th>
                  <th className="px-3 font-semibold whitespace-nowrap">In stage</th>
                  <th className="px-3 font-semibold text-right">Action</th>
                </tr>
              </thead>
              <tbody>
                {data.content.map((app) => (
                  <tr key={app.id} className="border-b hairline last:border-0 hover:bg-royal-500/5">
                    <td className="px-4 py-3">
                      <Link to={`/app/candidates/${app.candidate.id}`} className="flex items-center gap-3">
                        <Avatar name={app.candidate.fullName} />
                        <span className="min-w-0">
                          <span className="flex items-center gap-1.5 font-semibold">{app.candidate.fullName}{app.candidate.email && <FileText className="h-3.5 w-3.5 text-royal-400" aria-label="Has resume" />}</span>
                          <span className="text-muted block truncate text-xs">{app.candidate.email}</span>
                        </span>
                      </Link>
                    </td>
                    <td className="px-3">
                      <Link to={`/app/jobs/${app.job.id}`} className="font-medium">{app.job.title}</Link>
                      {app.job.department && <span className="text-muted block text-xs">{app.job.department}</span>}
                    </td>
                    <td className="px-3">{app.stage ? <StageBadge stage={app.stage} /> : <span className="text-muted">—</span>}</td>
                    <td className="px-3 whitespace-nowrap">{app.recruiter?.fullName || <span className="text-muted">—</span>}</td>
                    <td className="px-3 whitespace-nowrap">{formatDate(app.appliedAt)}</td>
                    <td className="px-3 whitespace-nowrap text-muted text-xs">{formatDuration(app.secondsInStage)}</td>
                    <td className="px-3 py-3 text-right">
                      <select
                        className="input !w-auto text-xs"
                        value={app.stage?.code}
                        onChange={(e) => move(app, e.target.value)}
                        aria-label={`Move ${app.candidate.fullName} to stage`}
                      >
                        <option value={app.stage?.code}>{app.stage?.name || humanize(app.stage?.code)}</option>
                        {(stages.data || [])
                          .filter((s) => s.active || s.code === app.stage?.code)
                          .filter((s) => s.code !== app.stage?.code)
                          .map((s) => <option key={s.code} value={s.code}>{s.name}</option>)}
                      </select>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
      {data && <Pagination page={data.page} size={data.size} totalPages={data.totalPages} totalElements={data.totalElements} onPage={setPage} />}
    </>
  )
}
