import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext'
import { Skeleton } from '../ui/Skeleton'

/** Requires login; when `roles` is given, also requires one of those roles. */
export default function ProtectedRoute({ roles, children }) {
  const { user, loading } = useAuth()
  const location = useLocation()

  if (loading) {
    return <div className="p-8"><Skeleton className="h-10 w-64" /></div>
  }
  if (!user || user.enabled === false || (user.status && user.status !== 'APPROVED')) {
    return <Navigate to="/login" replace state={{ from: location.pathname + location.search }} />
  }
  if (roles && !roles.includes(user.role)) {
    return <Navigate to="/app/dashboard" replace />
  }
  return children ?? <Outlet />
}
