import { Link } from 'react-router-dom'
import { motion } from 'framer-motion'
import { CalendarDays, MapPin, Users, Wallet } from 'lucide-react'
import { StatusBadge, Badge } from '../ui/Badge'
import Avatar from '../ui/Avatar'
import JobActions from './JobActions'
import { EMPLOYMENT_TYPES, EXPERIENCE_LEVELS, label } from '../../lib/constants'
import { formatDate, formatSalary } from '../../lib/format'

export default function JobCard({ job, onEdit, onChanged, onDeleted }) {
  return (
    <motion.article layout initial={{ opacity: 0, y: 8 }} animate={{ opacity: 1, y: 0 }} className="surface group flex flex-col rounded-2xl p-5 shadow-card transition hover:border-royal-400">
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <Link to={`/app/jobs/${job.id}`} className="font-display block truncate text-lg font-bold hover:text-royal-500">{job.title}</Link>
          <p className="text-muted text-sm">{job.department}</p>
        </div>
        <StatusBadge value={job.status} />
      </div>
      <div className="text-muted mt-3 flex flex-wrap gap-x-4 gap-y-1 text-xs">
        <span className="inline-flex items-center gap-1"><MapPin className="h-3.5 w-3.5" />{job.location}</span>
        <span className="inline-flex items-center gap-1"><Wallet className="h-3.5 w-3.5" />{formatSalary(job)}</span>
        {job.closingDate && <span className="inline-flex items-center gap-1"><CalendarDays className="h-3.5 w-3.5" />Closes {formatDate(job.closingDate)}</span>}
      </div>
      <div className="mt-3 flex flex-wrap gap-1.5">
        <Badge tone="purple">{label(EMPLOYMENT_TYPES, job.employmentType)}</Badge>
        <Badge tone="blue">{label(EXPERIENCE_LEVELS, job.experienceLevel)}</Badge>
        {(job.requiredSkills || []).slice(0, 3).map((s) => <Badge key={s}>{s}</Badge>)}
      </div>
      <div className="mt-4 flex items-center justify-between border-t hairline pt-3">
        <div className="flex items-center gap-2 text-sm">
          <Avatar name={job.recruiter?.fullName} size="sm" /><span className="text-muted text-xs">{job.recruiter?.fullName}</span>
        </div>
        <span className="inline-flex items-center gap-1 text-sm font-semibold"><Users className="h-4 w-4 text-royal-400" />{job.applicationCount ?? 0}</span>
      </div>
      <div className="mt-3"><JobActions job={job} compact onEdit={onEdit} onChanged={onChanged} onDeleted={onDeleted} /></div>
    </motion.article>
  )
}
