import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { ArrowLeft, CalendarClock, ExternalLink, MapPin, Phone, Video } from 'lucide-react'
import { useAsync } from '../../hooks/useAsync'
import { interviewsApi } from '../../api/interviews'
import { useAuth } from '../../context/AuthContext'
import { Skeleton } from '../../components/ui/Skeleton'
import { ErrorState } from '../../components/ui/States'
import { StatusBadge } from '../../components/ui/Badge'
import StarRating from '../../components/ui/StarRating'
import FeedbackForm from '../../components/interviews/FeedbackForm'
import InterviewForm from '../../components/interviews/InterviewForm'
import CancelInterviewDialog from '../../components/interviews/CancelInterviewDialog'
import { INTERVIEW_TYPES, RECOMMENDATIONS, label } from '../../lib/constants'
import { formatDate, formatDateTime, formatTime, toIsoDate } from '../../lib/format'

const ICON = { ONLINE: Video, OFFLINE: MapPin, PHONE: Phone }

function FeedbackView({ fb }) {
  const rec = RECOMMENDATIONS.find((r) => r.value === fb.recommendation)
  return (
    <div className="space-y-4">
      <div className="grid gap-3 sm:grid-cols-2">
        {[['Technical skills', fb.technicalRating], ['Communication', fb.communicationRating], ['Problem solving', fb.problemSolvingRating], ['Overall', fb.overallRating]].map(([l, v]) => (
          <div key={l} className="surface-2 flex items-center justify-between rounded-lg border hairline px-3 py-2"><span className="text-sm">{l}</span><StarRating value={v} readOnly size="sm" label={l} /></div>
        ))}
      </div>
      <p className="text-sm"><span className="text-muted">Recommendation: </span><StatusBadge value={fb.recommendation} /> <span className="sr-only">{rec?.label}</span></p>
      {fb.strengths && <div><h3 className="text-sm font-bold">Strengths</h3><p className="text-muted whitespace-pre-line text-sm">{fb.strengths}</p></div>}
      {fb.improvements && <div><h3 className="text-sm font-bold">Areas for improvement</h3><p className="text-muted whitespace-pre-line text-sm">{fb.improvements}</p></div>}
      <p className="text-muted text-xs">Submitted {formatDateTime(fb.submittedAt)}{fb.interviewer && <> by {fb.interviewer.fullName}</>}</p>
    </div>
  )
}

export default function InterviewDetail() {
  const { id } = useParams()
  const { user } = useAuth()
  const { data: i, loading, error, reload } = useAsync(() => interviewsApi.get(id), [id])
  const [resched, setResched] = useState(false)
  const [cancel, setCancel] = useState(false)

  if (loading && !i) return <div className="space-y-4"><Skeleton className="h-10 w-80" /><Skeleton className="h-64" /></div>
  if (error) return <ErrorState message={error} onRetry={reload} />
  const staff = user.role !== 'INTERVIEWER'
  const mine = i.interviewer?.id === user.id
  const today = toIsoDate(new Date())
  const canGiveFeedback = mine && i.status === 'SCHEDULED' && !i.feedback && i.interviewDate <= today
  const Icon = ICON[i.type] || CalendarClock

  return (
    <>
      <Link to="/app/interviews" className="text-muted mb-4 inline-flex items-center gap-1 text-sm hover:text-royal-500"><ArrowLeft className="h-4 w-4" />Interviews</Link>
      <div className="mb-6 flex flex-wrap items-start justify-between gap-4">
        <div>
          <div className="flex flex-wrap items-center gap-3"><h1 className="text-3xl font-extrabold">{i.candidate?.fullName}</h1><StatusBadge value={i.status} /></div>
          <p className="text-muted mt-1">{i.job?.title}</p>
        </div>
        {staff && i.status === 'SCHEDULED' && (
          <div className="flex gap-2">
            <button className="btn-secondary" onClick={() => setResched(true)}>Reschedule</button>
            <button className="btn-danger" onClick={() => setCancel(true)}>Cancel interview</button>
          </div>
        )}
      </div>

      <div className="grid gap-5 lg:grid-cols-[1fr_1.2fr]">
        <section className="surface h-fit rounded-2xl p-5 shadow-card">
          <h2 className="mb-3 text-base font-bold">Details</h2>
          <dl className="space-y-3 text-sm">
            <div className="flex justify-between gap-3"><dt className="text-muted">Date</dt><dd className="font-semibold">{formatDate(i.interviewDate)}</dd></div>
            <div className="flex justify-between gap-3"><dt className="text-muted">Time</dt><dd className="font-semibold">{formatTime(i.startTime)} – {formatTime(i.endTime)}</dd></div>
            <div className="flex justify-between gap-3"><dt className="text-muted">Type</dt><dd className="inline-flex items-center gap-1.5 font-semibold"><Icon className="h-4 w-4" />{label(INTERVIEW_TYPES, i.type)}</dd></div>
            <div className="flex justify-between gap-3"><dt className="text-muted">Interviewer</dt><dd className="font-semibold">{i.interviewer?.fullName}</dd></div>
            {i.scheduledBy && <div className="flex justify-between gap-3"><dt className="text-muted">Scheduled by</dt><dd>{i.scheduledBy.fullName}</dd></div>}
            {i.meetingLink && <div className="flex justify-between gap-3"><dt className="text-muted">Meeting link</dt><dd><a href={i.meetingLink} target="_blank" rel="noopener noreferrer" className="inline-flex items-center gap-1 font-semibold text-volt-500 hover:underline">Open link<ExternalLink className="h-3.5 w-3.5" /></a></dd></div>}
            {i.location && <div className="flex justify-between gap-3"><dt className="text-muted">Location</dt><dd>{i.location}</dd></div>}
            {i.rescheduleCount > 0 && <div className="flex justify-between gap-3"><dt className="text-muted">Rescheduled</dt><dd>{i.rescheduleCount}×</dd></div>}
            {i.cancelReason && <div><dt className="text-muted">Cancellation reason</dt><dd className="mt-0.5">{i.cancelReason}</dd></div>}
            {i.notes && <div><dt className="text-muted">Notes</dt><dd className="mt-0.5 whitespace-pre-line">{i.notes}</dd></div>}
          </dl>
          <Link to={`/app/candidates/${i.candidate?.id}`} className="btn-secondary mt-5 w-full">View candidate profile</Link>
        </section>

        <section className="surface rounded-2xl p-5 shadow-card">
          <h2 className="mb-3 text-base font-bold">Feedback</h2>
          {i.feedback && <FeedbackView fb={i.feedback} />}
          {!i.feedback && canGiveFeedback && <FeedbackForm interviewId={i.id} onSubmitted={reload} />}
          {!i.feedback && !canGiveFeedback && (
            <p className="text-muted py-8 text-center text-sm">
              {i.status === 'CANCELLED' ? 'This interview was cancelled.'
                : mine && i.interviewDate > today ? 'You can submit feedback on the day of the interview.'
                : mine ? 'Feedback has already been handled for this interview.'
                : 'The interviewer has not submitted feedback yet.'}
            </p>
          )}
        </section>
      </div>
      {staff && <InterviewForm open={resched} mode="reschedule" interview={i} onClose={() => setResched(false)} onSaved={reload} />}
      {staff && <CancelInterviewDialog open={cancel} interview={i} onClose={() => setCancel(false)} onCancelled={reload} />}
    </>
  )
}
