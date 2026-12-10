import { useEffect, useState } from 'react'
import Modal from '../ui/Modal'
import { Field, Textarea } from '../ui/Field'
import { interviewsApi } from '../../api/interviews'
import { useToast } from '../../context/ToastContext'
import { errorMessage } from '../../lib/errors'

export default function CancelInterviewDialog({ open, interview, onClose, onCancelled }) {
  const [reason, setReason] = useState('')
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)
  const toast = useToast()
  useEffect(() => { if (open) { setReason(''); setError(null) } }, [open])

  const submit = async () => {
    if (!reason.trim()) { setError('Give a reason so the interviewer knows why.'); return }
    setBusy(true)
    try {
      const res = await interviewsApi.cancel(interview.id, reason.trim())
      toast.success('Interview cancelled')
      onCancelled?.(res)
      onClose()
    } catch (e) { setError(errorMessage(e)) } finally { setBusy(false) }
  }
  return (
    <Modal open={open} onClose={onClose} size="sm" title="Cancel interview" description={interview ? `${interview.candidate?.fullName} · ${interview.job?.title}` : undefined}
      footer={<><button className="btn-secondary" onClick={onClose}>Keep interview</button><button className="btn-danger" onClick={submit} disabled={busy}>{busy ? 'Cancelling…' : 'Cancel interview'}</button></>}>
      <Field label="Reason" error={error} htmlFor="cancel-reason"><Textarea id="cancel-reason" rows={3} value={reason} onChange={(e) => setReason(e.target.value)} error={error} /></Field>
    </Modal>
  )
}
