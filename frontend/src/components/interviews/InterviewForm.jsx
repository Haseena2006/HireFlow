import { useEffect, useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { AlertTriangle } from 'lucide-react'
import Modal from '../ui/Modal'
import { Field, Input, Select, Textarea } from '../ui/Field'
import ApplicationPicker from './ApplicationPicker'
import { interviewSchema } from '../../lib/schemas'
import { INTERVIEW_TYPES } from '../../lib/constants'
import { applyFieldErrors, errorMessage } from '../../lib/errors'
import { interviewsApi } from '../../api/interviews'
import { usersApi } from '../../api/users'
import { useToast } from '../../context/ToastContext'
import { formatTime, toIsoDate } from '../../lib/format'

const blank = (extra = {}) => ({
  applicationId: '', interviewerId: '', interviewDate: toIsoDate(new Date()), startTime: '10:00', endTime: '11:00',
  type: 'ONLINE', meetingLink: '', location: '', notes: '', reason: '', ...extra,
})

/**
 * Schedule (mode="create") or reschedule (mode="reschedule") an interview.
 * `application` can pre-select the application; `defaultDate` pre-fills the date.
 */
export default function InterviewForm({ open, mode = 'create', interview, application, defaultDate, onClose, onSaved }) {
  const toast = useToast()
  const [picked, setPicked] = useState(application || null)
  const [interviewers, setInterviewers] = useState([])
  const [interviewersLoading, setInterviewersLoading] = useState(false)
  const [interviewersError, setInterviewersError] = useState(null)
  const [serverError, setServerError] = useState(null)
  const resched = mode === 'reschedule'
  const { register, handleSubmit, reset, setError, watch, formState: { errors, isSubmitting } } = useForm({
    resolver: zodResolver(interviewSchema),
    defaultValues: blank(),
  })
  const type = watch('type')

  useEffect(() => {
    if (!open) return
    setServerError(null)
    setPicked(application || null)
    setInterviewersError(null)
    setInterviewersLoading(true)
    if (resched && interview) {
      reset(blank({
        interviewerId: String(interview.interviewer.id), interviewDate: interview.interviewDate,
        startTime: formatTime(interview.startTime), endTime: formatTime(interview.endTime), type: interview.type,
        meetingLink: interview.meetingLink || '', location: interview.location || '',
      }))
    } else {
      reset(blank(defaultDate ? { interviewDate: defaultDate } : {}))
    }
    usersApi.lookup('INTERVIEWER')
      .then((list) => { setInterviewers(list); setInterviewersLoading(false) })
      .catch((err) => {
        setInterviewers([])
        setInterviewersLoading(false)
        setInterviewersError(errorMessage(err))
      })
  }, [open, resched, interview, application, defaultDate, reset])

  const onSubmit = async (v) => {
    setServerError(null)
    if (!resched && !picked) { setServerError('Choose the application to interview.'); return }
    const base = {
      interviewerId: Number(v.interviewerId), interviewDate: v.interviewDate, startTime: v.startTime, endTime: v.endTime,
      meetingLink: v.type === 'ONLINE' ? v.meetingLink : '', location: v.type === 'OFFLINE' ? v.location : '',
    }
    try {
      const saved = resched
        ? await interviewsApi.reschedule(interview.id, { ...base, reason: v.reason })
        : await interviewsApi.create({ ...base, applicationId: picked.id, type: v.type, notes: v.notes })
      toast.success(resched ? 'Interview rescheduled' : 'Interview scheduled')
      onSaved?.(saved)
      onClose()
    } catch (err) {
      if (!applyFieldErrors(err, setError)) setServerError(errorMessage(err))
    }
  }

  const e = (k) => errors[k]?.message
  return (
    <Modal
      open={open}
      onClose={onClose}
      title={resched ? 'Reschedule interview' : 'Schedule interview'}
      description={resched ? `${interview?.candidate?.fullName} · ${interview?.job?.title}` : undefined}
      footer={
        <>
          <button type="button" className="btn-secondary" onClick={onClose}>Cancel</button>
          <button type="submit" form="interview-form" className="btn-primary" disabled={isSubmitting}>{isSubmitting ? 'Saving…' : resched ? 'Reschedule' : 'Schedule interview'}</button>
        </>
      }
    >
      <form id="interview-form" onSubmit={handleSubmit(onSubmit)} className="grid gap-4 sm:grid-cols-2" noValidate>
        {serverError && (
          <div className="flex gap-2 rounded-lg bg-red-500/10 px-3 py-2 text-sm text-red-500 sm:col-span-2" role="alert"><AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />{serverError}</div>
        )}
        {!resched && (
          <div className="sm:col-span-2"><span className="label">Application</span><ApplicationPicker value={picked} onChange={setPicked} /></div>
        )}
        <Field label="Interviewer" error={e('interviewerId') || interviewersError} className="sm:col-span-2" htmlFor="interviewerId">
          <Select id="interviewerId" error={errors.interviewerId || interviewersError ? true : undefined} disabled={interviewersLoading} {...register('interviewerId')}>
            <option value="">Choose an interviewer</option>
            {interviewersLoading && <option disabled>Loading interviewers…</option>}
            {!interviewersLoading && interviewers.length === 0 && <option disabled>No active interviewers available — create one in Users</option>}
            {!interviewersLoading && interviewers.map((u) => <option key={u.id} value={u.id}>{u.fullName}</option>)}
          </Select>
          {interviewersError && <p className="field-error" role="alert">{interviewersError}</p>}
          {!interviewersLoading && interviewers.length === 0 && !interviewersError && <p className="text-muted mt-1 text-xs">Add an interviewer at <a href="/app/users" className="text-royal-500 hover:underline font-semibold">Users</a>.</p>}
        </Field>
        <Field label="Date" error={e('interviewDate')} htmlFor="interviewDate"><Input id="interviewDate" type="date" error={errors.interviewDate} {...register('interviewDate')} /></Field>
        <Field label="Type" error={e('type')} htmlFor="type">
          <Select id="type" disabled={resched} {...register('type')}>{INTERVIEW_TYPES.map((t) => <option key={t.value} value={t.value}>{t.label}</option>)}</Select>
        </Field>
        <Field label="Start time" error={e('startTime')} htmlFor="startTime"><Input id="startTime" type="time" error={errors.startTime} {...register('startTime')} /></Field>
        <Field label="End time" error={e('endTime')} htmlFor="endTime"><Input id="endTime" type="time" error={errors.endTime} {...register('endTime')} /></Field>
        {type === 'ONLINE' && (
          <Field label="Meeting link" error={e('meetingLink')} hint="Paste the link from your meeting tool. HireFlow does not create links." className="sm:col-span-2" htmlFor="meetingLink">
            <Input id="meetingLink" type="url" placeholder="https://" error={errors.meetingLink} {...register('meetingLink')} />
          </Field>
        )}
        {type === 'OFFLINE' && <Field label="Location" error={e('location')} className="sm:col-span-2" htmlFor="location"><Input id="location" error={errors.location} {...register('location')} /></Field>}
        {resched
          ? <Field label="Reason for rescheduling" error={e('reason')} className="sm:col-span-2" htmlFor="reason"><Textarea id="reason" rows={2} {...register('reason')} /></Field>
          : <Field label="Notes for the interviewer" error={e('notes')} className="sm:col-span-2" htmlFor="notes"><Textarea id="notes" rows={2} {...register('notes')} /></Field>}
      </form>
    </Modal>
  )
}
