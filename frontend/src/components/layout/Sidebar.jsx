import { NavLink, useLocation } from 'react-router-dom'
import { X } from 'lucide-react'
import Logo from './Logo'
import { NAV_BY_ROLE } from './nav'
import { useAuth } from '../../context/AuthContext'
import { humanize } from '../../lib/constants'

export default function Sidebar({ open, onClose }) {
  const { user } = useAuth()
  const items = NAV_BY_ROLE[user?.role] || []
  const location = useLocation()

  const isActive = (to) => {
    const [path, query] = to.split('?')
    if (location.pathname !== path && !location.pathname.startsWith(`${path}/`)) return false
    if (path === '/app/interviews') {
      const tab = new URLSearchParams(location.search).get('tab')
      return query ? tab === 'history' : tab !== 'history'
    }
    return true
  }

  return (
    <>
      {open && <div className="fixed inset-0 z-30 bg-ink-950/60 backdrop-blur-sm lg:hidden" onClick={onClose} />}
      <aside
        className={`fixed inset-y-0 left-0 z-40 flex w-64 flex-col bg-ink-900 text-slate-200 transition-transform duration-200 lg:translate-x-0 ${open ? 'translate-x-0' : '-translate-x-full'}`}
        aria-label="Main navigation"
      >
        <div className="flex h-16 items-center justify-between px-5">
          <Logo className="text-white" />
          <button className="btn-ghost !p-1.5 text-slate-300 lg:hidden" onClick={onClose} aria-label="Close menu"><X className="h-5 w-5" /></button>
        </div>
        <nav className="scroll-thin flex-1 space-y-1 overflow-y-auto px-3 py-3">
          {items.map(({ to, label, icon: Icon }) => {
            const active = isActive(to)
            return (
              <NavLink
                key={to}
                to={to}
                onClick={onClose}
                className={`group relative flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-semibold transition ${active ? 'bg-gradient-to-r from-royal-500/30 to-volt-500/10 text-white' : 'text-slate-400 hover:bg-white/5 hover:text-white'}`}
              >
                {active && <span className="absolute left-0 top-2 h-[calc(100%-1rem)] w-1 rounded-r bg-gradient-to-b from-royal-400 to-volt-400" />}
                <Icon className="h-[18px] w-[18px]" />
                {label}
              </NavLink>
            )
          })}
        </nav>
        <div className="m-3 rounded-xl border border-white/10 bg-white/5 p-3 text-xs">
          <p className="font-semibold text-white">{user?.fullName}</p>
          <p className="mt-0.5 text-slate-400">{humanize(user?.role)}</p>
        </div>
      </aside>
    </>
  )
}
