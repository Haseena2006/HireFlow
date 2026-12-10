import { useCallback, useEffect, useRef, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { Bell, CheckCheck } from 'lucide-react'
import { notificationsApi } from '../../api/notifications'
import { timeAgo } from '../../lib/format'
import { Skeleton } from '../ui/Skeleton'

const POLL_MS = 30000

export default function NotificationBell() {
  const [count, setCount] = useState(0)
  const [open, setOpen] = useState(false)
  const [items, setItems] = useState(null)
  const ref = useRef(null)
  const navigate = useNavigate()

  const refreshCount = useCallback(() => notificationsApi.unreadCount().then(setCount).catch(() => {}), [])

  useEffect(() => {
    refreshCount()
    const t = setInterval(refreshCount, POLL_MS)
    return () => clearInterval(t)
  }, [refreshCount])

  useEffect(() => {
    if (!open) return
    setItems(null)
    notificationsApi.list({ page: 0, size: 6 }).then((p) => setItems(p.content)).catch(() => setItems([]))
    const onDoc = (e) => ref.current && !ref.current.contains(e.target) && setOpen(false)
    document.addEventListener('mousedown', onDoc)
    return () => document.removeEventListener('mousedown', onDoc)
  }, [open])

  const openItem = async (n) => {
    setOpen(false)
    if (!n.read) {
      await notificationsApi.markRead(n.id).catch(() => {})
      refreshCount()
    }
    if (n.link && n.link.startsWith('/')) navigate(n.link)
  }
  const markAll = async () => {
    await notificationsApi.markAllRead().catch(() => {})
    setItems((its) => its?.map((i) => ({ ...i, read: true })))
    setCount(0)
  }

  return (
    <div className="relative" ref={ref}>
      <button className="btn-ghost relative !p-2" onClick={() => setOpen((o) => !o)} aria-label={`Notifications${count ? `, ${count} unread` : ''}`} aria-expanded={open}>
        <Bell className="h-5 w-5" />
        {count > 0 && (
          <span className="absolute right-0.5 top-0.5 grid min-w-[1.1rem] place-items-center rounded-full bg-gradient-to-br from-royal-500 to-volt-500 px-1 text-[10px] font-bold text-white" data-testid="unread-badge">
            {count > 99 ? '99+' : count}
          </span>
        )}
      </button>
      {open && (
        <div className="surface absolute right-0 z-50 mt-2 w-[min(92vw,22rem)] overflow-hidden rounded-2xl shadow-2xl">
          <div className="flex items-center justify-between border-b hairline px-4 py-3">
            <p className="text-sm font-bold">Notifications</p>
            <button className="text-xs font-semibold text-royal-500 hover:underline disabled:opacity-40" onClick={markAll} disabled={!count}>
              <CheckCheck className="mr-1 inline h-3.5 w-3.5" />Mark all read
            </button>
          </div>
          <div className="max-h-80 overflow-y-auto scroll-thin">
            {items === null && <div className="space-y-2 p-3"><Skeleton className="h-12" /><Skeleton className="h-12" /></div>}
            {items?.length === 0 && <p className="text-muted p-6 text-center text-sm">You're all caught up.</p>}
            {items?.map((n) => (
              <button key={n.id} onClick={() => openItem(n)} className="flex w-full gap-3 border-b hairline px-4 py-3 text-left transition last:border-0 hover:bg-royal-500/5">
                <span className={`mt-1.5 h-2 w-2 shrink-0 rounded-full ${n.read ? 'bg-transparent' : 'bg-royal-500'}`} />
                <span className="min-w-0 flex-1">
                  <span className="block truncate text-sm font-semibold">{n.title}</span>
                  <span className="text-muted line-clamp-2 text-xs">{n.message}</span>
                  <span className="text-muted mt-1 block text-[11px]">{timeAgo(n.createdAt)}</span>
                </span>
              </button>
            ))}
          </div>
          <Link to="/app/notifications" onClick={() => setOpen(false)} className="block border-t hairline px-4 py-2.5 text-center text-sm font-semibold text-royal-500 hover:bg-royal-500/5">
            View all notifications
          </Link>
        </div>
      )}
    </div>
  )
}
