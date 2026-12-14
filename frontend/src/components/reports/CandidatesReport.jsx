import PageHeader from '../../components/ui/PageHeader'
import { SkeletonRows } from '../../components/ui/Skeleton'
import { EmptyState, ErrorState } from '../../components/ui/States'
import { Badge, StageBadge } from '../../components/ui/Badge'
import Avatar from '../../components/ui/Avatar'
import Pagination from '../../components/ui/Pagination'
import { formatDate } from '../../lib/format'
import { Link } from 'react-router-dom'

export default function CandidatesReport({ data, loading, error, totalElements, totalPages, page, onPage }) {
  if (error) return <ErrorState message={error} />
  if (loading && !data) return <div className="p-4"><SkeletonRows rows={8} /></div>
  if (!data || data.content.length === 0) {
    return <EmptyState title="No candidates found" message="Try adjusting the date range or filters." />
  }

  return (
    <>
      <PageHeader title="Candidates Report" subtitle="All candidates within the selected period." />
      <div className="surface rounded-2xl shadow-card">
        <div className="scroll-thin overflow-x-auto">
          <table className="w-full min-w-[900px] text-sm">
            <thead>
              <tr className="text-muted border-b hairline text-left text-xs">
                <th className="px-4 py-3 font-semibold">Candidate</th>
                <th className="px-3 font-semibold">Email</th>
                <th className="px-3 font-semibold">Location</th>
                <th className="px-3 font-semibold">Experience</th>
                <th className="px-3 font-semibold">Skills</th>
                <th className="px-3 font-semibold text-right">Applications</th>
                <th className="px-3 font-semibold">Current Stage</th>
              </tr>
            </thead>
            <tbody>
              {data.content.map((c) => (
                <tr key={c.id} className="border-b hairline last:border-0 hover:bg-royal-500/5">
                  <td className="px-4 py-3">
                    <Link to={`/app/candidates/${c.id}`} className="flex items-center gap-3">
                      <Avatar name={c.fullName} />
                      <span className="min-w-0 font-semibold truncate">{c.fullName}</span>
                    </Link>
                  </td>
                  <td className="px-3 whitespace-nowrap text-muted text-xs">{c.email}</td>
                  <td className="px-3 whitespace-nowrap text-muted text-xs">{c.location || '—'}</td>
                  <td className="px-3 whitespace-nowrap">{c.experienceYears != null ? c.experienceYears + ' yrs' : '—'}</td>
                  <td className="px-3"><div className="flex flex-wrap gap-1">{(c.skills || []).slice(0, 4).map((s) => <Badge key={s}>{s}</Badge>)}</div></td>
                  <td className="px-3 whitespace-nowrap text-right text-muted text-xs">{c.applicationCount}</td>
                  <td className="px-3">{c.currentStage ? <StageBadge stage={c.currentStage} /> : <span className="text-muted">—</span>}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
      {totalElements > 0 && <Pagination page={page} totalPages={totalPages} totalElements={totalElements} size={20} onPage={onPage} />}
    </>
  )
}
