import { useState } from 'react'
import { Link } from 'react-router-dom'
import { CalendarClock, CheckCircle2, ClipboardCheck, Clock } from 'lucide-react'
import PageHeader from '../components/ui/PageHeader'
import KpiCard from '../components/ui/KpiCard'
import ChartCard from '../components/charts/ChartCard'
import OverviewKpis from '../components/charts/OverviewKpis'
import { ApplicationsByJobChart, ApplicationsOverTimeChart, FunnelChart, StageDonut } from '../components/charts/Charts'
import { Skeleton } from '../components/ui/Skeleton'
import { ErrorState, EmptyState } from '../components/ui/States'
import { StatusBadge } from '../components/ui/Badge'
import { useAuth } from '../context/AuthContext'
import { useOverview } from '../hooks/useOverview'
import { useAsync } from '../hooks/useAsync'
import { interviewsApi } from '../api/interviews'
import { formatDate, formatTime, toIsoDate } from '../lib/format'
import { label, INTERVIEW_TYPES } from '../lib/constants'

function StaffDashboard() {
  const { user } = useAuth()
  const [days, setDays] = useState(90)
  const { data, loading, error, reload } = useOverview(days)

  return (
    <>
      <PageHeader
        title={`Hello, ${user.fullName.split(' ')[0]}`}
        subtitle="Live numbers from your hiring data."
        actions={
          <select className="input !w-auto" value={days} onChange={(e) => setDays(Number(e.target.value))} aria-label="Time range">
            {[30, 90, 180, 365].map((d) => <option key={d} value={d}>Last {d} days</option>)}
          </select>
        }
      />
      {error && <ErrorState message={error} onRetry={reload} />}
      {!error && loading && !data && (
        <div className="grid grid-cols-2 gap-3 md:grid-cols-3 xl:grid-cols-5">{Array.from({ length: 10 }).map((_, i) => <Skeleton key={i} className="h-28" />)}</div>
      )}
      {data && (
        <div className="space-y-5">
          <OverviewKpis summary={data.summary} days={days} />
          <div className="grid gap-5 xl:grid-cols-3">
            <ChartCard title="Applications over time" subtitle={`Daily, last ${days} days`} className="xl:col-span-2"><ApplicationsOverTimeChart data={data.applicationsOverTime} /></ChartCard>
            <ChartCard title="Candidates by stage" subtitle="Where applications are right now"><StageDonut data={data.candidatesByStage} /></ChartCard>
            <ChartCard title="Recruitment funnel" subtitle="Applications that reached each stage" className="xl:col-span-2"><FunnelChart data={data.funnel} /></ChartCard>
            <ChartCard title="Applications by job" subtitle="Top jobs" empty={!data.applicationsByJob?.length && 'No applications yet.'}><ApplicationsByJobChart data={data.applicationsByJob} /></ChartCard>
          </div>
          <p className="text-muted text-right text-xs">More charts on the <Link className="font-semibold text-royal-500 hover:underline" to="/app/analytics">analytics page</Link>.</p>
        </div>
      )}
    </>
  )
}

function InterviewerDashboard() {
  const { user } = useAuth()
  const summary = useAsync(() => interviewsApi.summary(), [])
  const upcoming = useAsync(() => interviewsApi.list({ status: 'SCHEDULED', from: toIsoDate(new Date()), size: 6, sort: 'interviewDate,asc' }), [])
  const s = summary.data || {}

  return (
    <>
      <PageHeader title={`Hello, ${user.fullName.split(' ')[0]}`} subtitle="Your interviews and the feedback still waiting on you." />
      {summary.error && <ErrorState message={summary.error} onRetry={summary.reload} />}
      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        <KpiCard index={0} label="Upcoming" value={summary.data ? s.upcoming : undefined} icon={CalendarClock} />
        <KpiCard index={1} label="Today" value={summary.data ? s.today : undefined} icon={Clock} accent="from-amber-400 to-orange-500" />
        <KpiCard index={2} label="Feedback pending" value={summary.data ? s.pendingFeedback : undefined} icon={ClipboardCheck} accent="from-rose-400 to-red-600" />
        <KpiCard index={3} label="Completed" value={summary.data ? s.completed : undefined} icon={CheckCircle2} accent="from-emerald-400 to-green-600" />
      </div>
      <section className="surface mt-6 rounded-2xl p-5 shadow-card">
        <div className="mb-3 flex items-center justify-between">
          <h2 className="text-lg font-bold">Upcoming interviews</h2>
          <Link to="/app/interviews" className="text-sm font-semibold text-royal-500 hover:underline">See all</Link>
        </div>
        {upcoming.loading && <Skeleton className="h-32" />}
        {upcoming.error && <ErrorState message={upcoming.error} onRetry={upcoming.reload} />}
        {upcoming.data?.content?.length === 0 && <EmptyState icon={CalendarClock} title="Nothing scheduled" message="New interviews assigned to you will appear here." />}
        <ul className="divide-y hairline">
          {upcoming.data?.content?.map((i) => (
            <li key={i.id}>
              <Link to={`/app/interviews/${i.id}`} className="flex flex-wrap items-center gap-x-4 gap-y-1 py-3 hover:bg-royal-500/5">
                <div className="w-28 shrink-0">
                  <p className="text-sm font-bold">{formatDate(i.interviewDate)}</p>
                  <p className="text-muted text-xs">{formatTime(i.startTime)}–{formatTime(i.endTime)}</p>
                </div>
                <div className="min-w-0 flex-1">
                  <p className="truncate text-sm font-semibold">{i.candidate?.fullName}</p>
                  <p className="text-muted truncate text-xs">{i.job?.title} · {label(INTERVIEW_TYPES, i.type)}</p>
                </div>
                <StatusBadge value={i.status} />
              </Link>
            </li>
          ))}
        </ul>
      </section>
    </>
  )
}

export default function Dashboard() {
  const { user } = useAuth()
  return user.role === 'INTERVIEWER' ? <InterviewerDashboard /> : <StaffDashboard />
}
