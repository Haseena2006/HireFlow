import { lazy, Suspense } from 'react'
import { Navigate, Route, Routes } from 'react-router-dom'
import AppLayout from './components/layout/AppLayout'
import ProtectedRoute from './components/layout/ProtectedRoute'
import { Skeleton } from './components/ui/Skeleton'
import Landing from './pages/public/Landing'
import Login from './pages/public/Login'
import Register from './pages/public/Register'

const Dashboard = lazy(() => import('./pages/Dashboard'))
const Jobs = lazy(() => import('./pages/jobs/Jobs'))
const JobDetail = lazy(() => import('./pages/jobs/JobDetail'))
const Candidates = lazy(() => import('./pages/candidates/Candidates'))
const CandidateProfile = lazy(() => import('./pages/candidates/CandidateProfile'))
const Applications = lazy(() => import('./pages/applications/Applications'))
const Pipeline = lazy(() => import('./pages/Pipeline'))
const Interviews = lazy(() => import('./pages/interviews/Interviews'))
const InterviewDetail = lazy(() => import('./pages/interviews/InterviewDetail'))
const Analytics = lazy(() => import('./pages/Analytics'))
const Users = lazy(() => import('./pages/admin/Users'))
const Settings = lazy(() => import('./pages/admin/Settings'))
const Profile = lazy(() => import('./pages/Profile'))
const Notifications = lazy(() => import('./pages/Notifications'))
const Reports = lazy(() => import('./pages/Reports'))

const STAFF = ['ADMIN', 'RECRUITER']

const guard = (el, roles) => <ProtectedRoute roles={roles}>{el}</ProtectedRoute>

export default function App() {
  return (
    <Suspense fallback={<div className="p-8"><Skeleton className="h-10 w-72" /></div>}>
      <Routes>
        <Route path="/" element={<Landing />} />
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />

        <Route path="/app" element={<ProtectedRoute><AppLayout /></ProtectedRoute>}>
          <Route index element={<Navigate to="dashboard" replace />} />
          <Route path="dashboard" element={<Dashboard />} />
          <Route path="jobs" element={guard(<Jobs />, STAFF)} />
          <Route path="jobs/:id" element={guard(<JobDetail />, STAFF)} />
          <Route path="candidates" element={guard(<Candidates />, STAFF)} />
          <Route path="candidates/:id" element={<CandidateProfile />} />
          <Route path="applications" element={guard(<Applications />, STAFF)} />
          <Route path="pipeline" element={guard(<Pipeline />, STAFF)} />
          <Route path="interviews" element={<Interviews />} />
          <Route path="interviews/:id" element={<InterviewDetail />} />
          <Route path="analytics" element={guard(<Analytics />, STAFF)} />
          <Route path="users" element={guard(<Users />, ['ADMIN'])} />
          <Route path="settings" element={guard(<Settings />, ['ADMIN'])} />
          <Route path="profile" element={<Profile />} />
          <Route path="notifications" element={<Notifications />} />
          <Route path="reports" element={guard(<Reports />, STAFF)} />
          <Route path="*" element={<Navigate to="dashboard" replace />} />
        </Route>
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </Suspense>
  )
}
