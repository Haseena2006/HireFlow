import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { ArrowLeft, Briefcase, GraduationCap, Linkedin, Link2, Mail, MapPin, Pencil, Phone, Plus } from 'lucide-react'
import { useAsync } from '../../hooks/useAsync'
import { candidatesApi } from '../../api/candidates'
import { applicationsApi } from '../../api/applications'
import { interviewsApi } from '../../api/interviews'
import { jobsApi } from '../../api/jobs'
import { stagesApi } from '../../api/stages'
import { useAuth } from '../../context/AuthContext'
import { useToast } from '../../context/ToastContext'
import Avatar from '../../components/ui/Avatar'
import Tabs from '../../components/ui/Tabs'
import Modal from '../../components/ui/Modal'
import { Badge, StageBadge } from '../../components/ui/Badge'
import { Skeleton } from '../../components/ui/Skeleton'
import { EmptyState, ErrorState } from '../../components/ui/States'
import { Select } from '../../components/ui/Field'
import CandidateForm from '../../components/candidates/CandidateForm'
import ApplicationTimeline from '../../components/candidates/ApplicationTimeline'
import ResumePanel from '../../components/candidates/ResumePanel'
import NotesPanel from '../../components/candidates/NotesPanel'
import InterviewList from '../../components/interviews/InterviewList'
import InterviewForm from '../../components/interviews/InterviewForm'
import { errorMessage } from '../../lib/errors'
import { formatDate } from '../../lib/format'

function Info({ icon: Icon, children }) {
  if (!children) return null
  return <span className="inline-flex items-center gap-1.5 text-sm"><Icon className="text-muted h-4 w-4" />{children}</span>
}

function ApplyModal({ open, candidate, onClose, onApplied }) {
  const toast = useToast()
  const [jobId, setJobId] = useState('')
  const [busy, setBusy] = useState(false)
  const jobs = useAsync(() => (open ? jobsApi.options() : Promise.resolve([])), [open])
  const applied = new Set(candidate.applications.map((a) => a.job.id))
  const options = (jobs.data || []).filter((j) => j.status === 'PUBLISHED' && !applied.has(j.id))
  const submit = async () => {
    setBusy(true)
    try { await applicationsApi.create({ candidateId: candidate.id, jobId: Number(jobId) }); toast.success('Application added'); setJobId(''); onApplied(); onClose() }
    catch (e) { toast.error(errorMessage(e)) } finally { setBusy(false) }
  }
  return (
    <Modal open={open} onClose={onClose} size="sm" title="Add to a job" description="Creates an application in the Applied stage."
      footer={<><button className="btn-secondary" onClick={onClose}>Cancel</button><button className="btn-primary" disabled={!jobId || busy} onClick={submit}>Add application</button></>}>
      <Select value={jobId} onChange={(e) => setJobId(e.target.value)} aria-label="Job">
        <option value="">{options.length ? 'Choose a published job' : 'No other published jobs'}</option>
        {options.map((j) => <option key={j.id} value={j.id}>{j.title}</option>)}
      </Select>
    </Modal>
  )
}

export default function CandidateProfile() {
  const { id } = useParams()
  const { user } = useAuth()
  const staff = user.role !== 'INTERVIEWER'
  const [tab, setTab] = useState('overview')
  const [editing, setEditing] = useState(false)
  const [applying, setApplying] = useState(false)
  const [scheduleFor, setScheduleFor] = useState(null)

  const detail = useAsync(() => candidatesApi.get(id), [id])
  const stages = useAsync(() => stagesApi.list(), [])
  const interviews = useAsync(() => interviewsApi.list({ candidateId: id, size: 50, sort: 'interviewDate,desc' }), [id])

  if (detail.loading && !detail.data) return <div className="space-y-4"><Skeleton className="h-32" /><Skeleton className="h-64" /></div>
  if (detail.error) return <ErrorState message={detail.error} onRetry={detail.reload} />
  const c = detail.data
  const reloadAll = () => { detail.reload(); interviews.reload() }

  const tabs = [
    { id: 'overview', label: 'Overview' },
    { id: 'applications', label: 'Applications', count: c.applications.length },
    { id: 'resumes', label: 'Resumes', count: c.resumes.length },
    ...(staff ? [{ id: 'notes', label: 'Notes' }] : []),
    { id: 'interviews', label: 'Interviews', count: interviews.data?.totalElements },
  ]

  return (
    <>
      {staff && <Link to="/app/candidates" className="text-muted mb-4 inline-flex items-center gap-1 text-sm hover:text-royal-500"><ArrowLeft className="h-4 w-4" />All candidates</Link>}
      <header className="surface mb-5 flex flex-wrap items-start gap-5 rounded-2xl p-5 shadow-card">
        <Avatar name={c.fullName} size="lg" />
        <div className="min-w-0 flex-1">
          <h1 className="text-2xl font-extrabold sm:text-3xl">{c.fullName}</h1>
          <div className="mt-2 flex flex-wrap gap-x-5 gap-y-1.5">
            <Info icon={Mail}>{c.email}</Info><Info icon={Phone}>{c.phone}</Info><Info icon={MapPin}>{c.location}</Info>
            <Info icon={Briefcase}>{c.experienceYears} years experience</Info><Info icon={GraduationCap}>{c.education}</Info>
          </div>
          <div className="mt-3 flex flex-wrap gap-3">
            {c.linkedinUrl && <a href={c.linkedinUrl} target="_blank" rel="noopener noreferrer" className="inline-flex items-center gap-1.5 text-sm font-semibold text-volt-500 hover:underline"><Linkedin className="h-4 w-4" />LinkedIn</a>}
            {c.portfolioUrl && <a href={c.portfolioUrl} target="_blank" rel="noopener noreferrer" className="inline-flex items-center gap-1.5 text-sm font-semibold text-volt-500 hover:underline"><Link2 className="h-4 w-4" />Portfolio</a>}
          </div>
        </div>
        {staff && (
          <div className="flex gap-2">
            <button className="btn-secondary" onClick={() => setApplying(true)}><Plus className="h-4 w-4" />Add to job</button>
            <button className="btn-secondary" onClick={() => setEditing(true)}><Pencil className="h-4 w-4" />Edit</button>
          </div>
        )}
      </header>

      <div className="surface rounded-2xl shadow-card">
        <Tabs tabs={tabs} active={tab} onChange={setTab} />
        <div className="p-5">
          {tab === 'overview' && (
            <div className="grid gap-6 md:grid-cols-2">
              <div>
                <h2 className="mb-2 text-sm font-bold">Skills</h2>
                <div className="flex flex-wrap gap-1.5">{c.skills?.length ? c.skills.map((s) => <Badge key={s} tone="purple">{s}</Badge>) : <span className="text-muted text-sm">No skills listed.</span>}</div>
                <h2 className="mb-2 mt-6 text-sm font-bold">Added</h2>
                <p className="text-sm">{formatDate(c.createdAt)}</p>
              </div>
              <div>
                <h2 className="mb-2 text-sm font-bold">Applications</h2>
                {c.applications.length === 0 && <p className="text-muted text-sm">No applications yet.</p>}
                <ul className="space-y-2">
                  {c.applications.map((a) => (
                    <li key={a.id} className="surface-2 flex items-center justify-between gap-3 rounded-lg border hairline px-3 py-2">
                      <span className="min-w-0"><span className="block truncate text-sm font-semibold">{a.job.title}</span><span className="text-muted text-xs">Applied {formatDate(a.appliedAt)}</span></span>
                      <StageBadge stage={a.stage} />
                    </li>
                  ))}
                </ul>
              </div>
            </div>
          )}
          {tab === 'applications' && <ApplicationTimeline applications={c.applications} stages={stages.data || []} canManage={staff} onChanged={detail.reload} onSchedule={setScheduleFor} />}
          {tab === 'resumes' && <ResumePanel candidateId={c.id} resumes={c.resumes} canManage={staff} onChanged={detail.reload} />}
          {tab === 'notes' && staff && <NotesPanel candidateId={c.id} applications={c.applications} />}
          {tab === 'interviews' && (
            <>
              {interviews.loading && !interviews.data && <Skeleton className="h-24" />}
              {interviews.error && <ErrorState message={interviews.error} onRetry={interviews.reload} />}
              {interviews.data?.content?.length === 0 && <EmptyState title="No interviews" message={staff ? 'Schedule one from the Applications tab.' : 'No interviews for this candidate.'} />}
              {interviews.data?.content?.length > 0 && <InterviewList items={interviews.data.content} showCandidate={false} />}
            </>
          )}
        </div>
      </div>

      {staff && <CandidateForm open={editing} candidate={c} onClose={() => setEditing(false)} onSaved={detail.reload} />}
      {staff && <ApplyModal open={applying} candidate={c} onClose={() => setApplying(false)} onApplied={detail.reload} />}
      {staff && <InterviewForm open={Boolean(scheduleFor)} application={scheduleFor} onClose={() => setScheduleFor(null)} onSaved={reloadAll} />}
    </>
  )
}
