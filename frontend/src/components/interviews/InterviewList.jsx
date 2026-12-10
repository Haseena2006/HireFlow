import { Link } from 'react-router-dom'
import { Calendar, ExternalLink, MapPin, Phone, Video } from 'lucide-react'
import { StatusBadge } from '../ui/Badge'
import StarRating from '../ui/StarRating'
import { INTERVIEW_TYPES, label } from '../../lib/constants'
import { formatDate, formatTime } from '../../lib/format'

const TYPE_ICON = { ONLINE: Video, OFFLINE: MapPin, PHONE: Phone }

export default function InterviewList({ items, showCandidate = true }) {
  return (
    <ul className="divide-y hairline">
      {items.map((i) => {
        const Icon = TYPE_ICON[i.type] || Calendar
        return (
          <li key={i.id}>
            <Link to={`/app/interviews/${i.id}`} className="flex flex-wrap items-center gap-x-4 gap-y-2 px-4 py-3.5 transition hover:bg-royal-500/5">
              <div className="w-32 shrink-0">
                <p className="text-sm font-bold">{formatDate(i.interviewDate)}</p>
                <p className="text-muted text-xs">{formatTime(i.startTime)}–{formatTime(i.endTime)}</p>
              </div>
              <div className="min-w-0 flex-1">
                <p className="truncate text-sm font-semibold">{showCandidate ? i.candidate?.fullName : i.interviewer?.fullName}</p>
                <p className="text-muted flex items-center gap-1.5 truncate text-xs"><Icon className="h-3.5 w-3.5" />{label(INTERVIEW_TYPES, i.type)} · {i.job?.title}{showCandidate && i.interviewer && <> · with {i.interviewer.fullName}</>}</p>
              </div>
              {i.rating != null && <StarRating value={Math.round(i.rating)} readOnly size="sm" label="Overall rating" />}
              <StatusBadge value={i.status} />
              <ExternalLink className="text-muted h-4 w-4" aria-hidden="true" />
            </Link>
          </li>
        )
      })}
    </ul>
  )
}
