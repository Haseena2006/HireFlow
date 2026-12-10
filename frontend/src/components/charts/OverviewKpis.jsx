import { Briefcase, CalendarClock, CheckCircle2, Clock, FileInput, Percent, Trophy, UserCheck, UserX, Users } from 'lucide-react'
import KpiCard from '../ui/KpiCard'

export default function OverviewKpis({ summary, days }) {
  const s = summary || {}
  const items = [
    { label: 'Total jobs', value: s.totalJobs, icon: Briefcase },
    { label: 'Active jobs', value: s.activeJobs, icon: CheckCircle2, accent: 'from-emerald-400 to-teal-500' },
    { label: 'Total candidates', value: s.totalCandidates, icon: Users },
    { label: 'New applications', value: s.newApplications, icon: FileInput, hint: `Last ${days} days`, accent: 'from-volt-500 to-cyan-400' },
    { label: 'Interviews scheduled', value: s.interviewsScheduled, icon: CalendarClock, hint: 'Today and upcoming', accent: 'from-amber-400 to-orange-500' },
    { label: 'Selected', value: s.selectedCandidates, icon: UserCheck, accent: 'from-teal-400 to-emerald-500' },
    { label: 'Hired', value: s.hiredCandidates, icon: Trophy, accent: 'from-emerald-400 to-green-600' },
    { label: 'Rejected', value: s.rejectedCandidates, icon: UserX, accent: 'from-rose-400 to-red-600' },
    { label: 'Hiring conversion', value: s.hiringConversionRate, suffix: '%', decimals: 1, icon: Percent, hint: 'Hired ÷ all applications' },
    { label: 'Avg. time to hire', value: s.averageTimeToHireDays ?? undefined, suffix: ' d', decimals: 1, icon: Clock, hint: s.averageTimeToHireDays == null ? 'No hires yet' : 'Applied → hired', accent: 'from-fuchsia-500 to-royal-500' },
  ]
  return (
    <div className="grid grid-cols-2 gap-3 md:grid-cols-3 xl:grid-cols-5">
      {items.map((it, i) => <KpiCard key={it.label} index={i} {...it} />)}
    </div>
  )
}
