import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Bell, CheckCheck } from 'lucide-react'
import PageHeader from '../components/ui/PageHeader'
import Pagination from '../components/ui/Pagination'
import { SkeletonRows } from '../components/ui/Skeleton'
import { EmptyState, ErrorState } from '../components/ui/States'
import { Badge } from '../components/ui/Badge'
import { useAsync } from '../hooks/useAsync'
import { notificationsApi } from '../api/notifications'
import { useToast } from '../context/ToastContext'
import { humanize } from '../lib/constants'
import { formatDateTime } from '../lib/format'
import { errorMessage } from '../lib/errors'

export default function Notifications() {
  const [page, setPage] = useState(0)
  const [unread, setUnread] = useState(false)
  const toast = useToast()
  const navigate = useNavigate()
  const { data, loading, error, reload } = useAsync(() => notificationsApi.list({ page, size: 15, unread: unread || undefined }), [page, unread])

  const open = async (n) => {
    if (!n.read) { await notificationsApi.markRead(n.id).catch(() => {}); reload() }
    if (n.link?.startsWith('/')) navigate(n.link)
  }
  const markAll = async () => {
    try { const r = await notificationsApi.markAllRead(); toast.success(`Marked ${r?.updated ?? 'all'} as read`); reload() } catch (e) { toast.error(errorMessage(e)) }
  }

  return (
    <>
      <PageHeader
        title="Notifications"
        subtitle="Your notification history."
        actions={
          <>
            <label className="flex items-center gap-2 text-sm"><input type="checkbox" checked={unread} onChange={(e) => { setUnread(e.target.checked); setPage(0) }} className="accent-royal-500" />Unread only</label>
            <button className="btn-secondary" onClick={markAll}><CheckCheck className="h-4 w-4" />Mark all read</button>
          </>
        }
      />
      <div className="surface rounded-2xl shadow-card">
        {loading && !data && <div className="p-4"><SkeletonRows rows={6} /></div>}
        {error && <ErrorState message={error} onRetry={reload} />}
        {data?.content?.length === 0 && <EmptyState icon={Bell} title={unread ? 'No unread notifications' : 'No notifications yet'} message="You will be notified about applications, interviews and stage changes." />}
        <ul className="divide-y hairline">
          {data?.content?.map((n) => (
            <li key={n.id}>
              <button onClick={() => open(n)} className="flex w-full items-start gap-3 px-5 py-4 text-left transition hover:bg-royal-500/5">
                <span className={`mt-2 h-2 w-2 shrink-0 rounded-full ${n.read ? 'bg-slate-400/30' : 'bg-royal-500'}`} />
                <span className="min-w-0 flex-1">
                  <span className="flex flex-wrap items-center gap-2"><span className={`text-sm ${n.read ? 'font-medium' : 'font-bold'}`}>{n.title}</span><Badge tone="purple">{humanize(n.type)}</Badge></span>
                  <span className="text-muted mt-0.5 block text-sm">{n.message}</span>
                  <span className="text-muted mt-1 block text-xs">{formatDateTime(n.createdAt)}</span>
                </span>
              </button>
            </li>
          ))}
        </ul>
      </div>
      {data && <Pagination page={data.page} size={data.size} totalPages={data.totalPages} totalElements={data.totalElements} onPage={setPage} />}
    </>
  )
}
