import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { ArrowLeft, CalendarDays, MapPin, Wallet } from 'lucide-react'
import { useAsync } from '../../hooks/useAsync'
import { jobsApi } from '../../api/jobs'
import { applicationsApi } from '../../api/applications'
import { Skeleton } from '../../components/ui/Skeleton'
import { EmptyState, ErrorState } from '../../components/ui/States'
import { Badge, StageBadge, StatusBadge } from '../../components/ui/Badge'
import Pagination from '../../components/ui/Pagination'
import Avatar from '../../components/ui/Avatar'
import JobActions from '../../components/jobs/JobActions'
import JobForm from '../../components/jobs/JobForm'
import { EMPLOYMENT_TYPES, EXPERIENCE_LEVELS, label } from '../../lib/constants'
import { formatDate, formatDateTime, formatSalary } from '../../lib/format'

function TextBlock({ title, text }) {
  if (!text) return null
  return (
    <div>
      <h3 className="mb-1.5 text-sm font-bold">{title}</h3>
      <p className="text-muted whitespace-pre-line text-sm leading-relaxed">{text}</p>
    </div>
  )
}

export default function JobDetail() {
  const { id } = useParams()
  const navigate = useNavigate()
  const [page, setPage] = useState(0)
  const [editing, setEditing] = useState(false)
  const job = useAsync(() => jobsApi.get(id), [id])
  const apps = useAsync(() => applicationsApi.list({ jobId: id, page, size: 8, sort: 'appliedAt,desc' }), [id, page])

  if (job.loading && !job.data) return <div className="space-y-4"><Skeleton className="h-10 w-80" /><Skeleton className="h-64" /></div>
  if (job.error) return <ErrorState message={job.error} onRetry={job.reload} />
  const j = job.data

  return (
    <>
      <Link to="/app/jobs" className="text-muted mb-4 inline-flex items-center gap-1 text-sm hover:text-royal-500"><ArrowLeft className="h-4 w-4" />All jobs</Link>
      <div className="mb-6 flex flex-wrap items-start justify-between gap-4">
        <div>
          <div className="flex flex-wrap items-center gap-3"><h1 className="text-3xl font-extrabold">{j.title}</h1><StatusBadge value={j.status} /></div>
          <p className="text-muted mt-1">{j.department}</p>
        </div>
        <JobActions job={j} onEdit={() => setEditing(true)} onChanged={() => { job.reload(); apps.reload() }} onDeleted={() => navigate('/app/jobs')} />
      </div>

      <div className="grid gap-5 lg:grid-cols-[1.4fr_1fr]">
        <section className="surface space-y-5 rounded-2xl p-5 shadow-card">
          <div className="text-muted flex flex-wrap gap-x-5 gap-y-2 text-sm">
            <span className="inline-flex items-center gap-1.5"><MapPin className="h-4 w-4" />{j.location}</span>
            <span className="inline-flex items-center gap-1.5"><Wallet className="h-4 w-4" />{formatSalary(j)}</span>
            <span className="inline-flex items-center gap-1.5"><CalendarDays className="h-4 w-4" />Closes {formatDate(j.closingDate)}</span>
          </div>
          <div className="flex flex-wrap gap-1.5">
            <Badge tone="purple">{label(EMPLOYMENT_TYPES, j.employmentType)}</Badge>
            <Badge tone="blue">{label(EXPERIENCE_LEVELS, j.experienceLevel)}</Badge>
          </div>
          <TextBlock title="Description" text={j.description} />
          {j.requiredSkills?.length > 0 && (
            <div><h3 className="mb-1.5 text-sm font-bold">Required skills</h3><div className="flex flex-wrap gap-1.5">{j.requiredSkills.map((s) => <Badge key={s} tone="slate">{s}</Badge>)}</div></div>
          )}
          <TextBlock title="Responsibilities" text={j.responsibilities} />
          <TextBlock title="Requirements" text={j.requirements} />
        </section>

        <aside className="surface h-fit rounded-2xl p-5 shadow-card">
          <h2 className="mb-3 text-base font-bold">Details</h2>
          <dl className="space-y-3 text-sm">
            <div className="flex justify-between gap-3"><dt className="text-muted">Recruiter</dt><dd className="flex items-center gap-2 font-semibold"><Avatar name={j.recruiter?.fullName} size="sm" />{j.recruiter?.fullName}</dd></div>
            <div className="flex justify-between gap-3"><dt className="text-muted">Applications</dt><dd className="font-semibold">{j.applicationCount}</dd></div>
            <div className="flex justify-between gap-3"><dt className="text-muted">Created</dt><dd>{formatDateTime(j.createdAt)}</dd></div>
            <div className="flex justify-between gap-3"><dt className="text-muted">Published</dt><dd>{formatDateTime(j.publishedAt)}</dd></div>
            {j.closedAt && <div className="flex justify-between gap-3"><dt className="text-muted">Closed</dt><dd>{formatDateTime(j.closedAt)}</dd></div>}
          </dl>
          <Link to={`/app/pipeline?jobId=${j.id}`} className="btn-secondary mt-5 w-full">View in pipeline</Link>
        </aside>
      </div>

      <section className="surface mt-5 rounded-2xl p-5 shadow-card">
        <h2 className="mb-3 text-lg font-bold">Applicants</h2>
        {apps.loading && !apps.data && <Skeleton className="h-32" />}
        {apps.error && <ErrorState message={apps.error} onRetry={apps.reload} />}
        {apps.data?.content?.length === 0 && <EmptyState title="No applicants yet" message={j.status === 'PUBLISHED' ? 'Add a candidate to this job from the Candidates page.' : 'Publish the job to start accepting applications.'} />}
        <ul className="divide-y hairline">
          {apps.data?.content?.map((a) => (
            <li key={a.id}>
              <Link to={`/app/candidates/${a.candidate.id}`} className="flex flex-wrap items-center gap-3 py-3 hover:bg-royal-500/5">
                <Avatar name={a.candidate.fullName} />
                <div className="min-w-0 flex-1"><p className="truncate text-sm font-semibold">{a.candidate.fullName}</p><p className="text-muted truncate text-xs">{a.candidate.email}</p></div>
                <span className="text-muted text-xs">Applied {formatDate(a.appliedAt)}</span>
                <StageBadge stage={a.stage} />
              </Link>
            </li>
          ))}
        </ul>
        {apps.data && <Pagination page={apps.data.page} size={apps.data.size} totalPages={apps.data.totalPages} totalElements={apps.data.totalElements} onPage={setPage} />}
      </section>
      <JobForm open={editing} job={j} onClose={() => setEditing(false)} onSaved={() => job.reload()} />
    </>
  )
}
