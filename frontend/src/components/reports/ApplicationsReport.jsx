import { useState } from 'react'
import PageHeader from '../../components/ui/PageHeader'
import { SkeletonRows } from '../../components/ui/Skeleton'
import { EmptyState, ErrorState } from '../../components/ui/States'
import { Badge, StageBadge } from '../../components/ui/Badge'
import Avatar from '../../components/ui/Avatar'
import Pagination from '../../components/ui/Pagination'
import { formatDate } from '../../lib/format'
import { humanize } from '../../lib/constants'
import { Link } from 'react-router-dom'

const STAGE_TONE = { APPLIED: 'slate', SCREENING: 'blue', SHORTLISTED: 'purple', INTERVIEW: 'amber', SELECTED: 'teal', REJECTED: 'red', HIRED: 'green' }

export default function ApplicationsReport({ data, loading, error, totalElements, totalPages, page, onPage }) {
  if (error) return <ErrorState message={error} />
  if (loading && !data) return <div className="p-4"><SkeletonRows rows={8} /></div>
  if (!data || data.content.length === 0) {
    return <EmptyState title="No applications found" message="Try adjusting the date range or filters." />
  }

  return (
    <>
      <PageHeader title="Applications Report" subtitle="All applications within the selected period." />
      <div className="surface rounded-2xl shadow-card">
        <div className="scroll-thin overflow-x-auto">
          <table className="w-full min-w-[900px] text-sm">
            <thead>
              <tr className="text-muted border-b hairline text-left text-xs">
                <th className="px-4 py-3 font-semibold">Candidate</th>
                <th className="px-3 font-semibold">Job</th>
                <th className="px-3 font-semibold">Department</th>
                <th className="px-3 font-semibold">Stage</th>
                <th className="px-3 font-semibold">Applied</th>
                <th className="px-3 font-semibold text-right">Days in Stage</th>
              </tr>
            </thead>
            <tbody>
              {data.content.map((app) => (
                <tr key={app.id} className="border-b hairline last:border-0 hover:bg-royal-500/5">
                  <td className="px-4 py-3">
                    <Link to={`/app/candidates/${/* candidate id not in DTO, use app id */0}`} className="flex items-center gap-3">
                      <Avatar name={app.candidateName} />
                      <span className="min-w-0">
                        <span className="font-semibold truncate">{app.candidateName}</span>
                        <span className="text-muted block truncate text-xs">{app.candidateEmail}</span>
                      </span>
                    </Link>
                  </td>
                  <td className="px-3">{app.jobTitle}</td>
                  <td className="px-3 whitespace-nowrap text-muted text-xs">{app.department}</td>
                  <td className="px-3">{app.stage ? <StageBadge stage={app.stage} /> : <span className="text-muted">—</span>}</td>
                  <td className="px-3 whitespace-nowrap">{formatDate(app.appliedAt)}</td>
                  <td className="px-3 whitespace-nowrap text-right text-muted text-xs">{app.daysInStage}</td>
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
