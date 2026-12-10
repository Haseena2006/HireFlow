import { useState } from 'react'
import { Pause, Pencil, Play, Trash2, XCircle } from 'lucide-react'
import ConfirmDialog from '../ui/ConfirmDialog'
import { jobsApi } from '../../api/jobs'
import { useAuth } from '../../context/AuthContext'
import { useToast } from '../../context/ToastContext'
import { errorMessage } from '../../lib/errors'

const COPY = {
  publish: { title: 'Publish this job?', msg: 'It will accept applications immediately.', ok: 'Publish', done: 'Published' },
  pause: { title: 'Pause this job?', msg: 'Candidates will not be able to apply until you publish it again.', ok: 'Pause', done: 'Paused' },
  close: { title: 'Close this job?', msg: 'Closing stops new applications. Existing candidates stay in the pipeline.', ok: 'Close job', done: 'Closed' },
  delete: { title: 'Delete this job?', msg: 'This permanently removes the job. Jobs that already have applications cannot be deleted.', ok: 'Delete job', done: 'Deleted', danger: true },
}

/** Row of action buttons (edit / publish / pause / close / delete) for a job. */
export default function JobActions({ job, onEdit, onChanged, onDeleted, compact = false }) {
  const { user } = useAuth()
  const toast = useToast()
  const [pending, setPending] = useState(null)

  const canManage = user.role === 'ADMIN' || job.recruiter?.id === user.id
  if (!canManage) return null

  const run = async () => {
    try {
      if (pending === 'delete') { await jobsApi.remove(job.id); toast.success(COPY.delete.done); onDeleted?.(job) }
      else { const updated = await jobsApi.action(job.id, pending); toast.success(COPY[pending].done); onChanged?.(updated) }
      setPending(null)
    } catch (err) {
      toast.error(errorMessage(err))
      setPending(null)
    }
  }

  const btn = compact ? 'btn-ghost !p-1.5' : 'btn-secondary'
  const text = (t) => (compact ? null : t)
  return (
    <>
      <div className="flex flex-wrap items-center gap-1.5">
        <button className={btn} onClick={() => onEdit?.(job)} aria-label="Edit job" title="Edit"><Pencil className="h-4 w-4" />{text('Edit')}</button>
        {['DRAFT', 'PAUSED', 'CLOSED'].includes(job.status) && <button className={btn} onClick={() => setPending('publish')} aria-label="Publish job" title="Publish"><Play className="h-4 w-4 text-emerald-500" />{text(job.status === 'CLOSED' ? 'Reopen' : 'Publish')}</button>}
        {job.status === 'PUBLISHED' && <button className={btn} onClick={() => setPending('pause')} aria-label="Pause job" title="Pause"><Pause className="h-4 w-4 text-amber-500" />{text('Pause')}</button>}
        {job.status !== 'CLOSED' && <button className={btn} onClick={() => setPending('close')} aria-label="Close job" title="Close"><XCircle className="h-4 w-4 text-red-500" />{text('Close')}</button>}
        {!job.applicationCount && <button className={btn} onClick={() => setPending('delete')} aria-label="Delete job" title="Delete"><Trash2 className="h-4 w-4 text-red-500" />{text('Delete')}</button>}
      </div>
      <ConfirmDialog
        open={Boolean(pending)}
        title={pending ? COPY[pending].title : ''}
        message={pending ? `${job.title}: ${COPY[pending].msg}` : ''}
        confirmLabel={pending ? COPY[pending].ok : ''}
        danger={pending ? COPY[pending].danger || pending === 'close' : false}
        onConfirm={run}
        onClose={() => setPending(null)}
      />
    </>
  )
}
