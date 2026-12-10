import { useEffect, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { CalendarClock, CalendarDays, List, Plus } from 'lucide-react'
import PageHeader from '../../components/ui/PageHeader'
import Pagination from '../../components/ui/Pagination'
import Tabs from '../../components/ui/Tabs'
import { SkeletonRows } from '../../components/ui/Skeleton'
import { EmptyState, ErrorState } from '../../components/ui/States'
import InterviewList from '../../components/interviews/InterviewList'
import InterviewForm from '../../components/interviews/InterviewForm'
import CalendarView from '../../components/interviews/CalendarView'
import { useAuth } from '../../context/AuthContext'
import { useAsync } from '../../hooks/useAsync'
import { interviewsApi } from '../../api/interviews'
import { usersApi } from '../../api/users'
import { INTERVIEW_STATUSES, humanize } from '../../lib/constants'
import { toIsoDate } from '../../lib/format'

function StaffView() {
  const [view, setView] = useState('calendar')
  const [status, setStatus] = useState('')
  const [interviewerId, setInterviewerId] = useState('')
  const [page, setPage] = useState(0)
  const [form, setForm] = useState({ open: false, date: undefined })
  const [refresh, setRefresh] = useState(0)
  const interviewers = useAsync(() => usersApi.lookup('INTERVIEWER'), [])
  useEffect(() => setPage(0), [status, interviewerId])
  const { data, loading, error, reload } = useAsync(
    () => (view === 'list' ? interviewsApi.list({ status, interviewerId, page, size: 12, sort: 'interviewDate,desc' }) : Promise.resolve(null)),
    [view, status, interviewerId, page, refresh],
  )
  const saved = () => { setRefresh((r) => r + 1); reload() }

  return (
    <>
      <PageHeader title="Interviews" subtitle="Schedule, reschedule and track every interview."
        actions={
          <>
            <div className="flex gap-1" role="group" aria-label="View">
              <button className={`btn-secondary ${view === 'calendar' ? '!border-royal-500' : ''}`} aria-pressed={view === 'calendar'} onClick={() => setView('calendar')}><CalendarDays className="h-4 w-4" />Calendar</button>
              <button className={`btn-secondary ${view === 'list' ? '!border-royal-500' : ''}`} aria-pressed={view === 'list'} onClick={() => setView('list')}><List className="h-4 w-4" />List</button>
            </div>
            <button className="btn-primary" onClick={() => setForm({ open: true, date: toIsoDate(new Date()) })}><Plus className="h-4 w-4" />Schedule interview</button>
          </>
        } />
      {view === 'calendar' && <CalendarView canSchedule refreshKey={refresh} onDayClick={(d) => setForm({ open: true, date: d })} />}
      {view === 'list' && (
        <>
          <div className="mb-4 flex flex-wrap gap-3">
            <select className="input !w-auto" value={status} onChange={(e) => setStatus(e.target.value)} aria-label="Filter by status"><option value="">All statuses</option>{INTERVIEW_STATUSES.map((s) => <option key={s} value={s}>{humanize(s)}</option>)}</select>
            <select className="input !w-auto" value={interviewerId} onChange={(e) => setInterviewerId(e.target.value)} aria-label="Filter by interviewer"><option value="">All interviewers</option>{(interviewers.data || []).map((u) => <option key={u.id} value={u.id}>{u.fullName}</option>)}</select>
          </div>
          <div className="surface rounded-2xl shadow-card">
            {error && <ErrorState message={error} onRetry={reload} />}
            {loading && !data && <div className="p-4"><SkeletonRows rows={6} /></div>}
            {data?.content?.length === 0 && <EmptyState icon={CalendarClock} title="No interviews found" message="Schedule an interview from here or from a candidate's profile." />}
            {data?.content?.length > 0 && <InterviewList items={data.content} />}
          </div>
          {data && <Pagination page={data.page} size={data.size} totalPages={data.totalPages} totalElements={data.totalElements} onPage={setPage} />}
        </>
      )}
      <InterviewForm open={form.open} defaultDate={form.date} onClose={() => setForm({ open: false })} onSaved={saved} />
    </>
  )
}

function InterviewerView() {
  const [params, setParams] = useSearchParams()
  const tab = params.get('tab') === 'history' ? 'history' : 'upcoming'
  const [page, setPage] = useState(0)
  useEffect(() => setPage(0), [tab])
  const today = toIsoDate(new Date())
  const { data, loading, error, reload } = useAsync(
    () => (tab === 'upcoming'
      ? interviewsApi.list({ status: 'SCHEDULED', from: today, page, size: 10, sort: 'interviewDate,asc' })
      : interviewsApi.list({ page, size: 10, sort: 'interviewDate,desc', to: today })),
    [tab, page],
  )
  const items = tab === 'history' ? data?.content?.filter((i) => i.status !== 'SCHEDULED' || i.interviewDate < today) : data?.content

  return (
    <>
      <PageHeader title={tab === 'upcoming' ? 'My interviews' : 'Interview history'} subtitle={tab === 'upcoming' ? 'Interviews assigned to you.' : 'Past and cancelled interviews, with your feedback.'} />
      <Tabs tabs={[{ id: 'upcoming', label: 'Upcoming' }, { id: 'history', label: 'History' }]} active={tab} onChange={(t) => setParams(t === 'history' ? { tab: 'history' } : {})} />
      <div className="surface mt-4 rounded-2xl shadow-card">
        {error && <ErrorState message={error} onRetry={reload} />}
        {loading && !data && <div className="p-4"><SkeletonRows rows={5} /></div>}
        {items?.length === 0 && <EmptyState icon={CalendarClock} title={tab === 'upcoming' ? 'No upcoming interviews' : 'No interview history yet'} message="Interviews assigned to you will appear here." />}
        {items?.length > 0 && <InterviewList items={items} />}
      </div>
      {data && <Pagination page={data.page} size={data.size} totalPages={data.totalPages} totalElements={data.totalElements} onPage={setPage} />}
    </>
  )
}

export default function Interviews() {
  const { user } = useAuth()
  return user.role === 'INTERVIEWER' ? <InterviewerView /> : <StaffView />
}
