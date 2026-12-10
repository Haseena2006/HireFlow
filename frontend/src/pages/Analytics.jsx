import { useState } from 'react'
import PageHeader from '../components/ui/PageHeader'
import ChartCard from '../components/charts/ChartCard'
import OverviewKpis from '../components/charts/OverviewKpis'
import {
  ApplicationsByJobChart, ApplicationsOverTimeChart, FunnelChart, HiringTrendsChart, InterviewOutcomesChart, JobsByStatusChart, StageDonut,
} from '../components/charts/Charts'
import { Skeleton } from '../components/ui/Skeleton'
import { ErrorState } from '../components/ui/States'
import { StatusBadge } from '../components/ui/Badge'
import { useOverview } from '../hooks/useOverview'
import { Link } from 'react-router-dom'

export default function Analytics() {
  const [days, setDays] = useState(90)
  const { data, loading, error, reload } = useOverview(days)
  const hasOutcomes = data && (data.interviewOutcomes?.byStatus?.length || data.interviewOutcomes?.byRecommendation?.length)

  return (
    <>
      <PageHeader
        title="Analytics"
        subtitle="Every figure is calculated from your PostgreSQL records."
        actions={
          <select className="input !w-auto" value={days} onChange={(e) => setDays(Number(e.target.value))} aria-label="Time range">
            {[7, 30, 90, 180, 365].map((d) => <option key={d} value={d}>Last {d} days</option>)}
          </select>
        }
      />
      {error && <ErrorState message={error} onRetry={reload} />}
      {!error && loading && !data && <div className="grid gap-4 md:grid-cols-2">{Array.from({ length: 6 }).map((_, i) => <Skeleton key={i} className="h-72" />)}</div>}
      {data && (
        <div className="space-y-5">
          <OverviewKpis summary={data.summary} days={days} />
          <div className="grid gap-5 xl:grid-cols-2">
            <ChartCard title="Applications over time" subtitle={`Daily, last ${days} days`}><ApplicationsOverTimeChart data={data.applicationsOverTime} /></ChartCard>
            <ChartCard title="Candidates by recruitment stage"><StageDonut data={data.candidatesByStage} /></ChartCard>
            <ChartCard title="Applications by job" subtitle="Top 10 jobs" empty={!data.applicationsByJob?.length && 'No applications yet.'}><ApplicationsByJobChart data={data.applicationsByJob} /></ChartCard>
            <ChartCard title="Jobs by status" subtitle="Current breakdown across job openings" empty={!data.jobsByStatus?.length && 'No jobs yet.'}><JobsByStatusChart data={data.jobsByStatus} /></ChartCard>
            <ChartCard title="Hiring trends" subtitle="Applications received and hires, by month"><HiringTrendsChart data={data.hiringTrends} /></ChartCard>
            <ChartCard title="Interview outcomes" empty={!hasOutcomes && 'No interviews yet.'}><InterviewOutcomesChart outcomes={data.interviewOutcomes} /></ChartCard>
            <ChartCard title="Recruitment funnel" subtitle="Applications that reached each stage or beyond"><FunnelChart data={data.funnel} /></ChartCard>
          </div>
          <ChartCard title="Job performance" subtitle="Applications, interviews and hires per job">
            <div className="scroll-thin overflow-x-auto">
              <table className="w-full min-w-[640px] text-sm">
                <thead>
                  <tr className="text-muted border-b hairline text-left text-xs">
                    <th className="py-2 pr-3 font-semibold">Job</th><th className="px-3 font-semibold">Status</th>
                    <th className="px-3 text-right font-semibold">Applications</th><th className="px-3 text-right font-semibold">Interviews</th>
                    <th className="px-3 text-right font-semibold">Hired</th><th className="px-3 text-right font-semibold">Conversion</th><th className="pl-3 text-right font-semibold">Avg. days to hire</th>
                  </tr>
                </thead>
                <tbody>
                  {data.jobPerformance?.length === 0 && <tr><td colSpan={7} className="text-muted py-8 text-center">No jobs yet.</td></tr>}
                  {data.jobPerformance?.map((j) => (
                    <tr key={j.jobId} className="border-b hairline last:border-0">
                      <td className="py-2.5 pr-3 font-semibold"><Link to={`/app/jobs/${j.jobId}`} className="hover:text-royal-500">{j.title}</Link></td>
                      <td className="px-3"><StatusBadge value={j.status} /></td>
                      <td className="px-3 text-right tabular-nums">{j.applications}</td>
                      <td className="px-3 text-right tabular-nums">{j.interviews}</td>
                      <td className="px-3 text-right tabular-nums">{j.hired}</td>
                      <td className="px-3 text-right tabular-nums">{j.conversionRate != null ? `${Number(j.conversionRate).toFixed(1)}%` : '—'}</td>
                      <td className="pl-3 text-right tabular-nums">{j.averageDaysToHire != null ? Number(j.averageDaysToHire).toFixed(1) : '—'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </ChartCard>
        </div>
      )}
    </>
  )
}
