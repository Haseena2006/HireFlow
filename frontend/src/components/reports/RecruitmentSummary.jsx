import { useState } from 'react'
import { Briefcase, CheckCircle2, Users, FileInput, CalendarClock, UserCheck, Trophy, UserX, Percent, Clock } from 'lucide-react'
import PageHeader from '../../components/ui/PageHeader'
import KpiCard from '../../components/ui/KpiCard'
import { Skeleton } from '../../components/ui/Skeleton'
import { EmptyState, ErrorState } from '../../components/ui/States'
import { useAsync } from '../../hooks/useAsync'
import { reportsApi } from '../../api/reports'

const DEFAULT_RANGE = () => {
  const to = new Date()
  const from = new Date()
  from.setDate(to.getDate() - 89)
  return { from: from.toISOString().slice(0, 10), to: to.toISOString().slice(0, 10) }
}

export default function RecruitmentSummary({ summary, loading, error }) {
  const [fromDate, setFromDate] = useState(DEFAULT_RANGE().from)
  const [toDate, setToDate] = useState(DEFAULT_RANGE().to)
  const [jobId, setJobId] = useState('')
  const [department, setDepartment] = useState('')
  const [jobs, setJobs] = useState([])
  const [departments, setDepartments] = useState([])

  const data = useAsync(() => reportsApi.summary({ fromDate, toDate, jobId: jobId || undefined, department: department || undefined }), [fromDate, toDate, jobId, department])

  const ref = useAsync(() => {
    reportsApi.jobs().then(setJobs)
    reportsApi.departments().then(setDepartments)
  }, [])

  const s = data.data || summary || {}
  const items = [
    { label: 'Total jobs', value: s.totalJobs, icon: Briefcase },
    { label: 'Active jobs', value: s.activeJobs, icon: CheckCircle2, accent: 'from-emerald-400 to-teal-500' },
    { label: 'Total candidates', value: s.totalCandidates, icon: Users },
    { label: 'New applications', value: s.newApplications, icon: FileInput, hint: 'Last 90 days', accent: 'from-volt-500 to-cyan-400' },
    { label: 'Interviews scheduled', value: s.interviewsScheduled, icon: CalendarClock, accent: 'from-amber-400 to-orange-500' },
    { label: 'Selected', value: s.selectedCandidates, icon: UserCheck, accent: 'from-teal-400 to-emerald-500' },
    { label: 'Hired', value: s.hiredCandidates, icon: Trophy, accent: 'from-emerald-400 to-green-600' },
    { label: 'Rejected', value: s.rejectedCandidates, icon: UserX, accent: 'from-rose-400 to-red-600' },
    { label: 'Hiring conversion', value: s.hiringConversionRate, suffix: '%', decimals: 1, icon: Percent },
    { label: 'Avg. time to hire', value: s.averageTimeToHireDays, suffix: ' d', decimals: 1, icon: Clock },
  ]

  return (
    <>
      <PageHeader
        title="Recruitment Summary"
        subtitle="Key hiring metrics for the selected period."
        actions={
          <>
            <input className="input !w-40" type="date" value={fromDate} onChange={(e) => setFromDate(e.target.value)} />
            <span className="mx-2 text-muted text-sm">to</span>
            <input className="input !w-40" type="date" value={toDate} onChange={(e) => setToDate(e.target.value)} />
            <select className="input" value={jobId} onChange={(e) => setJobId(e.target.value)}>
              <option value="">All jobs</option>{jobs.map((j) => <option key={j.id} value={j.id}>{j.title}</option>)}
            </select>
            <select className="input" value={department} onChange={(e) => setDepartment(e.target.value)}>
              <option value="">All departments</option>{departments.map((d) => <option key={d} value={d}>{d}</option>)}
            </select>
          </>
        }
      />

      {error && <ErrorState message={error} />}
      {loading && !data.data && (
        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-5">{Array.from({ length: 10 }).map((_, i) => <Skeleton key={i} className="h-28" />)}</div>
      )}
      {data.data && (
        <div className="grid gap-3 md:grid-cols-2 xl:grid-cols-5">
          {items.map((it, i) => <KpiCard key={it.label} index={i} {...it} />)}
        </div>
      )}
    </>
  )
}
