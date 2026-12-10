import { useMemo, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import PageHeader from '../components/ui/PageHeader'
import PipelineBoard from '../components/pipeline/PipelineBoard'
import { Skeleton } from '../components/ui/Skeleton'
import { ErrorState } from '../components/ui/States'
import { useAsync } from '../hooks/useAsync'
import { applicationsApi } from '../api/applications'
import { jobsApi } from '../api/jobs'
import { usersApi } from '../api/users'

export default function Pipeline() {
  const [params, setParams] = useSearchParams()
  const [jobId, setJobId] = useState(params.get('jobId') || '')
  const [recruiterId, setRecruiterId] = useState('')
  const jobs = useAsync(() => jobsApi.options(), [])
  const recruiters = useAsync(() => usersApi.lookup('RECRUITER'), [])
  const { data, loading, error, reload } = useAsync(() => applicationsApi.pipeline({ jobId, recruiterId }), [jobId, recruiterId])

  const total = useMemo(() => (data?.columns || []).reduce((a, c) => a + c.count, 0), [data])
  const changeJob = (v) => { setJobId(v); setParams(v ? { jobId: v } : {}) }

  return (
    <>
      <PageHeader
        title="Pipeline"
        subtitle={data ? `${total} applications. Drag a card to another stage to move it.` : 'Drag a card to another stage to move it.'}
        actions={
          <>
            <select className="input !w-auto" value={jobId} onChange={(e) => changeJob(e.target.value)} aria-label="Filter by job">
              <option value="">All jobs</option>{(jobs.data || []).map((j) => <option key={j.id} value={j.id}>{j.title}</option>)}
            </select>
            <select className="input !w-auto" value={recruiterId} onChange={(e) => setRecruiterId(e.target.value)} aria-label="Filter by recruiter">
              <option value="">All recruiters</option>{(recruiters.data || []).map((r) => <option key={r.id} value={r.id}>{r.fullName}</option>)}
            </select>
          </>
        }
      />
      {error && <ErrorState message={error} onRetry={reload} />}
      {!error && loading && !data && <div className="flex gap-3 overflow-hidden">{Array.from({ length: 5 }).map((_, i) => <Skeleton key={i} className="h-96 w-72 shrink-0" />)}</div>}
      {data && <PipelineBoard columns={data.columns} onSaved={() => { /* counts already updated optimistically */ }} />}
    </>
  )
}
