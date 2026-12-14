import { useState, useEffect } from 'react'
import { Download } from 'lucide-react'
import PageHeader from '../components/ui/PageHeader'
import { ErrorState } from '../components/ui/States'
import { useAsync } from '../hooks/useAsync'
import { reportsApi } from '../api/reports'
import { useToast } from '../context/ToastContext'
import RecruitmentSummary from '../components/reports/RecruitmentSummary'
import ApplicationsReport from '../components/reports/ApplicationsReport'
import CandidatesReport from '../components/reports/CandidatesReport'
import HiringRejectionReport from '../components/reports/HiringRejectionReport'

const TABS = [
  { id: 'summary', label: 'Recruitment Summary' },
  { id: 'applications', label: 'Applications Report' },
  { id: 'candidates', label: 'Candidates Report' },
  { id: 'hiring-rejection', label: 'Hiring & Rejection' },
]

const DEFAULT_RANGE = () => {
  const to = new Date()
  const from = new Date()
  from.setDate(to.getDate() - 89)
  return { from: from.toISOString().slice(0, 10), to: to.toISOString().slice(0, 10) }
}

export default function Reports() {
  const toast = useToast()
  const [tab, setTab] = useState('summary')
  const [fromDate, setFromDate] = useState(DEFAULT_RANGE().from)
  const [toDate, setToDate] = useState(DEFAULT_RANGE().to)
  const [jobId, setJobId] = useState('')
  const [department, setDepartment] = useState('')
  const [page, setPage] = useState(0)
  const [jobs, setJobs] = useState([])
  const [departments, setDepartments] = useState([])


  useEffect(() => {
    let isMounted = true

    const loadFilterOptions = async () => {
      try {
        const [jobsData, departmentsData] = await Promise.all([
          reportsApi.jobs(),
          reportsApi.departments(),
        ])

        if (isMounted) {
          setJobs(Array.isArray(jobsData) ? jobsData : [])
          setDepartments(
            Array.isArray(departmentsData) ? departmentsData : []
          )
        }
      } catch (error) {
        console.error('Failed to load report filter options:', error)
      }
    }

    loadFilterOptions()

    return () => {
      isMounted = false
    }
  }, [])


  const summary = useAsync(() => reportsApi.summary({ fromDate, toDate, jobId: jobId || undefined, department: department || undefined }), [fromDate, toDate, jobId, department])
  const applications = useAsync(() => reportsApi.applications({ fromDate, toDate, jobId: jobId || undefined, department: department || undefined, page, size: 20 }), [fromDate, toDate, jobId, department, page])
  const candidates = useAsync(() => reportsApi.candidates({ fromDate, toDate, jobId: jobId || undefined, department: department || undefined, page, size: 20 }), [fromDate, toDate, jobId, department, page])
  const hiringRejection = useAsync(() => reportsApi.hiringRejection({ fromDate, toDate, jobId: jobId || undefined, department: department || undefined }), [fromDate, toDate, jobId, department])

  const download = async (type) => {
    try {
      const params = { fromDate, toDate, jobId: jobId || undefined, department: department || undefined }
      const blob = await (type === 'csv' ? reportsApi.exportCsv(params) : reportsApi.exportExcel(params))
      const url = window.URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url
      a.download = type === 'csv' ? 'hireflow-applications-report.csv' : 'hireflow-applications-report.xlsx'
      document.body.appendChild(a)
      a.click()
      window.URL.revokeObjectURL(url)
      document.body.removeChild(a)
      toast.success(`Report exported as ${type.toUpperCase()}`)
    } catch (e) {
      toast.error('Failed to export report.')
    }
  }

  return (
    <>
      <PageHeader
        title="Reports"
        subtitle="Recruitment analytics and exportable reports."
        actions={
          <>
            <button className="btn-secondary" onClick={() => download('csv')}><Download className="h-4 w-4" />CSV</button>
            <button className="btn-secondary" onClick={() => download('excel')}><Download className="h-4 w-4" />Excel</button>
          </>
        }
      />

      <div className="mb-6 flex flex-wrap items-end justify-between gap-3 sm:items-center sm:justify-end">
        <div className="flex flex-wrap gap-3">
          <input className="input !w-40" type="date" value={fromDate} onChange={(e) => setFromDate(e.target.value)} />
          <span className="mx-2 text-muted text-sm">to</span>
          <input className="input !w-40" type="date" value={toDate} onChange={(e) => setToDate(e.target.value)} />
          <select className="input" value={jobId} onChange={(e) => setJobId(e.target.value)}>
            <option value="">All jobs</option>{jobs.map((j) => <option key={j.id} value={j.id}>{j.title}</option>)}
          </select>
          <select className="input" value={department} onChange={(e) => setDepartment(e.target.value)}>
            <option value="">All departments</option>{departments.map((d) => <option key={d} value={d}>{d}</option>)}
          </select>
          <button className="btn-secondary" onClick={() => { setFromDate(DEFAULT_RANGE().from); setToDate(DEFAULT_RANGE().to); setJobId(''); setDepartment(''); setPage(0) }}>Reset filters</button>
        </div>
      </div>

      {(summary.error || applications.error || candidates.error || hiringRejection.error) && (
        <ErrorState message="Could not load report data. Please try again." />
      )}

      <div className="space-y-6">
        {tab === 'summary' && <RecruitmentSummary summary={summary.data} loading={summary.loading} error={summary.error} />}
        {tab === 'applications' && <ApplicationsReport data={applications.data} loading={applications.loading} error={applications.error} totalElements={applications.data?.totalElements ?? 0} totalPages={applications.data?.totalPages ?? 1} page={page} onPage={setPage} />}
        {tab === 'candidates' && <CandidatesReport data={candidates.data} loading={candidates.loading} error={candidates.error} totalElements={candidates.data?.totalElements ?? 0} totalPages={candidates.data?.totalPages ?? 1} page={page} onPage={setPage} />}
        {tab === 'hiring-rejection' && <HiringRejectionReport stats={hiringRejection.data} loading={hiringRejection.loading} error={hiringRejection.error} />}
      </div>

      <div className="mt-4 flex flex-wrap items-center gap-2 text-xs text-muted">
        <span>{fromDate}</span> <span className="text-slate-500">to</span> <span>{toDate}</span>
        {(jobId || department) && <span className="flex items-center gap-1">Filters active</span>}
      </div>
    </>
  )
}
