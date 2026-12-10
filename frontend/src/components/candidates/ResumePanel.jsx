import { useState } from 'react'
import { Download, Eye, FileText, Trash2 } from 'lucide-react'
import Dropzone from '../ui/Dropzone'
import ConfirmDialog from '../ui/ConfirmDialog'
import { Badge } from '../ui/Badge'
import { candidatesApi } from '../../api/candidates'
import { useToast } from '../../context/ToastContext'
import { errorMessage } from '../../lib/errors'
import { formatDateTime } from '../../lib/format'

const kb = (n) => (n >= 1048576 ? `${(n / 1048576).toFixed(1)} MB` : `${Math.max(1, Math.round(n / 1024))} KB`)

export default function ResumePanel({ candidateId, resumes, canManage, onChanged }) {
  const toast = useToast()
  const [busy, setBusy] = useState(false)
  const [progress, setProgress] = useState(0)
  const [toDelete, setToDelete] = useState(null)

  const upload = async (file) => {
    setBusy(true); setProgress(0)
    try {
      await candidatesApi.uploadResume(candidateId, file, setProgress)
      toast.success('Resume uploaded')
      onChanged?.()
    } catch (e) { toast.error(errorMessage(e, 'Upload failed.')) } finally { setBusy(false) }
  }

  // The API needs the JWT, so files are fetched as a blob instead of a plain link.
  const open = async (r, inline) => {
    try {
      const blob = await candidatesApi.resumeBlob(r.id, inline)
      const url = URL.createObjectURL(new Blob([blob], { type: 'application/pdf' }))
      if (inline) {
        window.open(url, '_blank', 'noopener')
      } else {
        const a = document.createElement('a')
        a.href = url; a.download = r.originalFilename; document.body.appendChild(a); a.click(); a.remove()
      }
      setTimeout(() => URL.revokeObjectURL(url), 60000)
    } catch (e) { toast.error(errorMessage(e, 'Could not open the resume.')) }
  }

  const remove = async () => {
    try { await candidatesApi.deleteResume(toDelete.id); toast.success('Resume deleted'); setToDelete(null); onChanged?.() }
    catch (e) { toast.error(errorMessage(e)); setToDelete(null) }
  }

  return (
    <div className="space-y-4">
      {canManage && <Dropzone onFile={upload} busy={busy} progress={progress} />}
      {resumes.length === 0 && <p className="text-muted py-4 text-center text-sm">No resume uploaded yet.</p>}
      <ul className="space-y-2">
        {resumes.map((r) => (
          <li key={r.id} className="surface-2 flex flex-wrap items-center gap-3 rounded-xl border hairline px-4 py-3">
            <FileText className="h-5 w-5 shrink-0 text-royal-400" />
            <div className="min-w-0 flex-1">
              <p className="flex items-center gap-2 truncate text-sm font-semibold">{r.originalFilename}{r.current && <Badge tone="green">Current</Badge>}</p>
              <p className="text-muted text-xs">{kb(r.sizeBytes)} · {formatDateTime(r.uploadedAt)}{r.uploadedBy && <> · {r.uploadedBy.fullName}</>}</p>
            </div>
            <button className="btn-ghost !p-2" onClick={() => open(r, true)} aria-label={`Preview ${r.originalFilename}`} title="Preview"><Eye className="h-4 w-4" /></button>
            <button className="btn-ghost !p-2" onClick={() => open(r, false)} aria-label={`Download ${r.originalFilename}`} title="Download"><Download className="h-4 w-4" /></button>
            {canManage && <button className="btn-ghost !p-2 text-red-500" onClick={() => setToDelete(r)} aria-label={`Delete ${r.originalFilename}`} title="Delete"><Trash2 className="h-4 w-4" /></button>}
          </li>
        ))}
      </ul>
      <ConfirmDialog open={Boolean(toDelete)} danger title="Delete resume?" message={toDelete ? `${toDelete.originalFilename} will be permanently removed.` : ''} confirmLabel="Delete resume" onConfirm={remove} onClose={() => setToDelete(null)} />
    </div>
  )
}
