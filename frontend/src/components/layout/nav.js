import {
  BarChart3, Bell, Briefcase, CalendarClock, ClipboardList, History, KanbanSquare, LayoutDashboard, Settings, UserCog, Users,
} from 'lucide-react'

const ADMIN = [
  { to: '/app/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/app/users', label: 'Users', icon: UserCog },
  { to: '/app/jobs', label: 'Jobs', icon: Briefcase },
  { to: '/app/candidates', label: 'Candidates', icon: Users },
  { to: '/app/applications', label: 'Applications', icon: ClipboardList },
  { to: '/app/pipeline', label: 'Pipeline', icon: KanbanSquare },
  { to: '/app/interviews', label: 'Interviews', icon: CalendarClock },
  { to: '/app/analytics', label: 'Analytics', icon: BarChart3 },
  { to: '/app/reports', label: 'Reports', icon: BarChart3 },
  { to: '/app/notifications', label: 'Notifications', icon: Bell },
  { to: '/app/settings', label: 'Settings', icon: Settings },
]
const RECRUITER = [
  { to: '/app/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/app/jobs', label: 'Jobs', icon: Briefcase },
  { to: '/app/candidates', label: 'Candidates', icon: Users },
  { to: '/app/applications', label: 'Applications', icon: ClipboardList },
  { to: '/app/pipeline', label: 'Pipeline', icon: KanbanSquare },
  { to: '/app/interviews', label: 'Interviews', icon: CalendarClock },
  { to: '/app/analytics', label: 'Analytics', icon: BarChart3 },
  { to: '/app/reports', label: 'Reports', icon: BarChart3 },
  { to: '/app/notifications', label: 'Notifications', icon: Bell },
]
const INTERVIEWER = [
  { to: '/app/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/app/interviews', label: 'My interviews', icon: CalendarClock },
  { to: '/app/interviews?tab=history', label: 'Interview history', icon: History },
  { to: '/app/notifications', label: 'Notifications', icon: Bell },
]
export const NAV_BY_ROLE = { ADMIN, RECRUITER, INTERVIEWER }
