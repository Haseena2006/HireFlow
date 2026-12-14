import PageHeader from '../../components/ui/PageHeader'
import { Skeleton } from '../../components/ui/Skeleton'
import { EmptyState, ErrorState } from '../../components/ui/States'
import { Badge } from '../../components/ui/Badge'
import { Trophy, UserX, BarChart3 } from 'lucide-react'
import KpiCard from '../../components/ui/KpiCard'

const STAGE_TONE = { APPLIED: 'slate', SCREENING: 'blue', SHORTLISTED: 'purple', INTERVIEW: 'amber', SELECTED: 'teal', REJECTED: 'red', HIRED: 'green' }

export default function HiringRejectionReport({ stats, loading, error }) {
  if (error) return <ErrorState message={error} />
  if (loading && !stats) return <div className="p-4"><Skeleton className="h-28" /></div>
  if (!stats) return <EmptyState title="No data" message="Try adjusting the date range or filters." />

  const { totalApplications, hiredCount, rejectedCount, hiringRate, rejectionRate, byStage } = stats

  return (
    <>
      <PageHeader title="Hiring & Rejection Report" subtitle="Hiring and rejection rates by stage." />
      <div className="grid gap-3 md:grid-cols-4">
        <KpiCard index={0} label="Total applications" value={totalApplications} icon={BarChart3} />
        <KpiCard index={1} label="Hired" value={hiredCount} icon={Trophy} accent="from-emerald-400 to-green-600" />
        <KpiCard index={2} label="Rejected" value={rejectedCount} icon={UserX} accent="from-rose-400 to-red-600" />
        <KpiCard index={3} label="Hiring rate" value={hiringRate} suffix="%" decimals={1} icon={Trophy} accent="from-emerald-400 to-green-600" />
        <KpiCard index={4} label="Rejection rate" value={rejectionRate} suffix="%" decimals={1} icon={UserX} accent="from-rose-400 to-red-600" />
      </div>

      <div className="mt-6 surface rounded-2xl p-5 shadow-card">
        <h3 className="text-base font-bold mb-4">Stage-wise breakdown</h3>
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead>
              <tr className="text-muted border-b hairline text-left text-xs">
                <th className="px-4 py-3 font-semibold">Stage</th>
                <th className="px-3 font-semibold text-right">Count</th>
                <th className="px-3 font-semibold text-right">Share</th>
              </tr>
            </thead>
            <tbody>
              {(byStage || []).map((s) => {
                const share = totalApplications > 0 ? ((s.count / totalApplications) * 100).toFixed(1) : 0
                return (
                  <tr key={s.code} className="border-b hairline last:border-0">
                    <td className="px-4 py-3">
                      <span className="inline-flex items-center gap-1.5 whitespace-nowrap rounded-full px-2.5 py-0.5 text-xs font-semibold" style={{ background: `${(s.color || '#64748b')}26`, color: s.color || '#64748b' }}>
                        <span className="h-1.5 w-1.5 rounded-full" style={{ background: s.color || '#64748b' }} />
                        {s.name}
                      </span>
                    </td>
                    <td className="px-3 whitespace-nowrap text-right">{s.count}</td>
                    <td className="px-3 whitespace-nowrap text-right text-muted">{share}%</td>
                  </tr>
                )
              })}
              {(byStage || []).length === 0 && (
                <tr><td colSpan={3} className="px-4 py-8 text-center text-muted">No data</td></tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      <div className="mt-4 flex flex-wrap items-center gap-2 text-xs text-muted">
        <span>Hiring rate: <span className="font-semibold">{hiringRate}%</span></span>
        <span>Rejection rate: <span className="font-semibold">{rejectionRate}%</span></span>
      </div>
    </>
  )
}
