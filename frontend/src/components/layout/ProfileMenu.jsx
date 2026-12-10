import { useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { ChevronDown, LogOut, UserCircle } from 'lucide-react'
import { useAuth } from '../../context/AuthContext'
import { humanize } from '../../lib/constants'
import Avatar from '../ui/Avatar'

export default function ProfileMenu() {
  const { user, logout } = useAuth()
  const [open, setOpen] = useState(false)
  const ref = useRef(null)
  const navigate = useNavigate()

  useEffect(() => {
    const onDoc = (e) => ref.current && !ref.current.contains(e.target) && setOpen(false)
    document.addEventListener('mousedown', onDoc)
    return () => document.removeEventListener('mousedown', onDoc)
  }, [])

  const signOut = async () => { await logout(); navigate('/login', { replace: true }) }

  return (
    <div className="relative" ref={ref}>
      <button className="btn-ghost !px-1.5 !py-1" onClick={() => setOpen((o) => !o)} aria-expanded={open} aria-label="Account menu">
        <Avatar name={user?.fullName} />
        <ChevronDown className="hidden h-4 w-4 sm:block" />
      </button>
      {open && (
        <div className="surface absolute right-0 z-50 mt-2 w-60 overflow-hidden rounded-2xl shadow-2xl">
          <div className="border-b hairline px-4 py-3">
            <p className="truncate text-sm font-bold">{user?.fullName}</p>
            <p className="text-muted truncate text-xs">{user?.email}</p>
            <p className="mt-1 text-xs font-semibold text-royal-500">{humanize(user?.role)}</p>
          </div>
          <button className="flex w-full items-center gap-2 px-4 py-2.5 text-sm hover:bg-royal-500/10" onClick={() => { setOpen(false); navigate('/app/profile') }}>
            <UserCircle className="h-4 w-4" />Profile and password
          </button>
          <button className="flex w-full items-center gap-2 px-4 py-2.5 text-sm text-red-500 hover:bg-red-500/10" onClick={signOut}>
            <LogOut className="h-4 w-4" />Log out
          </button>
        </div>
      )}
    </div>
  )
}
