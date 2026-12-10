import { useState } from 'react'
import { StickyNote, Trash2 } from 'lucide-react'
import Avatar from '../ui/Avatar'
import { Skeleton } from '../ui/Skeleton'
import { ErrorState } from '../ui/States'
import { useAsync } from '../../hooks/useAsync'
import { candidatesApi } from '../../api/candidates'
import { useAuth } from '../../context/AuthContext'
import { useToast } from '../../context/ToastContext'
import { errorMessage } from '../../lib/errors'
import { timeAgo } from '../../lib/format'

export default function NotesPanel({ candidateId, applications }) {
  const { user } = useAuth()
  const toast = useToast()
  const [content, setContent] = useState('')
  const [applicationId, setApplicationId] = useState('')
  const [busy, setBusy] = useState(false)
  const { data, loading, error, reload } = useAsync(() => candidatesApi.notes(candidateId), [candidateId])

  const add = async (e) => {
    e.preventDefault()
    if (!content.trim()) return
    setBusy(true)
    try {
      await candidatesApi.addNote(candidateId, { content: content.trim(), applicationId: applicationId ? Number(applicationId) : undefined })
      setContent(''); toast.success('Note added'); reload()
    } catch (err) { toast.error(errorMessage(err)) } finally { setBusy(false) }
  }
  const remove = async (n) => {
    try { await candidatesApi.deleteNote(n.id); toast.success('Note deleted'); reload() } catch (err) { toast.error(errorMessage(err)) }
  }

  return (
    <div className="space-y-5">
      <form onSubmit={add} className="space-y-2">
        <textarea className="input" rows={3} placeholder="Write a note for the hiring team" aria-label="New note" value={content} onChange={(e) => setContent(e.target.value)} />
        <div className="flex flex-wrap items-center gap-2">
          {applications.length > 1 && (
            <select className="input !w-auto" value={applicationId} onChange={(e) => setApplicationId(e.target.value)} aria-label="Related application">
              <option value="">General note</option>{applications.map((a) => <option key={a.id} value={a.id}>{a.job.title}</option>)}
            </select>
          )}
          <button className="btn-primary ml-auto" disabled={busy || !content.trim()}>Add note</button>
        </div>
      </form>
      {loading && !data && <Skeleton className="h-24" />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {data?.length === 0 && <p className="text-muted py-4 text-center text-sm"><StickyNote className="mx-auto mb-2 h-6 w-6" />No notes yet.</p>}
      <ul className="space-y-3">
        {data?.map((n) => (
          <li key={n.id} className="surface-2 flex gap-3 rounded-xl border hairline p-4">
            <Avatar name={n.author.fullName} size="sm" />
            <div className="min-w-0 flex-1">
              <p className="text-xs"><span className="font-semibold">{n.author.fullName}</span><span className="text-muted"> · {timeAgo(n.createdAt)}</span></p>
              <p className="mt-1 whitespace-pre-line text-sm">{n.content}</p>
            </div>
            {(user.role === 'ADMIN' || n.author.id === user.id) && <button className="btn-ghost h-fit !p-1.5 text-red-500" onClick={() => remove(n)} aria-label="Delete note"><Trash2 className="h-4 w-4" /></button>}
          </li>
        ))}
      </ul>
    </div>
  )
}
