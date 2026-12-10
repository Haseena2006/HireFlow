import { useEffect, useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import Modal from '../ui/Modal'
import { Field, Input, Select } from '../ui/Field'
import { candidateSchema } from '../../lib/schemas'
import { applyFieldErrors, errorMessage } from '../../lib/errors'
import { candidatesApi } from '../../api/candidates'
import { jobsApi } from '../../api/jobs'
import { useToast } from '../../context/ToastContext'
import { parseSkills } from '../../lib/format'

const EMPTY = { fullName: '', email: '', phone: '', location: '', skills: '', experienceYears: '', education: '', linkedinUrl: '', portfolioUrl: '', jobId: '' }
const toForm = (c) => c ? {
  ...EMPTY, ...c, phone: c.phone || '', location: c.location || '', education: c.education || '',
  linkedinUrl: c.linkedinUrl || '', portfolioUrl: c.portfolioUrl || '', skills: (c.skills || []).join(', '),
  experienceYears: c.experienceYears ?? '', jobId: '',
} : EMPTY

export default function CandidateForm({ open, candidate, onClose, onSaved }) {
  const toast = useToast()
  const [jobs, setJobs] = useState([])
  const [serverError, setServerError] = useState(null)
  const { register, handleSubmit, reset, setError, formState: { errors, isSubmitting } } = useForm({
    resolver: zodResolver(candidateSchema), defaultValues: toForm(candidate),
  })

  useEffect(() => { if (open) { reset(toForm(candidate)); setServerError(null) } }, [open, candidate, reset])
  useEffect(() => {
    if (open && !candidate) jobsApi.options().then((o) => setJobs(o.filter((j) => j.status === 'PUBLISHED'))).catch(() => {})
  }, [open, candidate])

  const onSubmit = async (v) => {
    setServerError(null)
    const body = {
      fullName: v.fullName, email: v.email, phone: v.phone || null, location: v.location || null,
      skills: parseSkills(v.skills), experienceYears: v.experienceYears ?? 0, education: v.education || null,
      linkedinUrl: v.linkedinUrl || null, portfolioUrl: v.portfolioUrl || null,
    }
    if (!candidate && v.jobId) body.jobId = Number(v.jobId)
    try {
      const saved = candidate ? await candidatesApi.update(candidate.id, body) : await candidatesApi.create(body)
      toast.success(candidate ? 'Candidate saved' : 'Candidate added')
      onSaved?.(saved)
      onClose()
    } catch (err) {
      if (!applyFieldErrors(err, setError)) setServerError(errorMessage(err))
    }
  }
  const e = (k) => errors[k]?.message

  return (
    <Modal open={open} onClose={onClose} size="lg" title={candidate ? 'Edit candidate' : 'Add candidate'}
      footer={<><button type="button" className="btn-secondary" onClick={onClose}>Cancel</button><button type="submit" form="candidate-form" className="btn-primary" disabled={isSubmitting}>{isSubmitting ? 'Saving…' : candidate ? 'Save changes' : 'Add candidate'}</button></>}>
      <form id="candidate-form" onSubmit={handleSubmit(onSubmit)} className="grid gap-4 sm:grid-cols-2" noValidate>
        <Field label="Full name" error={e('fullName')} htmlFor="c-fullName"><Input id="c-fullName" error={errors.fullName} {...register('fullName')} /></Field>
        <Field label="Email" error={e('email')} htmlFor="c-email"><Input id="c-email" type="email" error={errors.email} {...register('email')} /></Field>
        <Field label="Phone" error={e('phone')} htmlFor="c-phone"><Input id="c-phone" error={errors.phone} {...register('phone')} /></Field>
        <Field label="Location" error={e('location')} htmlFor="c-location"><Input id="c-location" error={errors.location} {...register('location')} /></Field>
        <Field label="Experience (years)" error={e('experienceYears')} htmlFor="c-exp"><Input id="c-exp" type="number" step="0.5" min="0" error={errors.experienceYears} {...register('experienceYears')} /></Field>
        <Field label="Education" error={e('education')} htmlFor="c-edu"><Input id="c-edu" error={errors.education} {...register('education')} /></Field>
        <Field label="Skills" error={e('skills')} hint="Separate skills with commas." className="sm:col-span-2" htmlFor="c-skills"><Input id="c-skills" error={errors.skills} {...register('skills')} /></Field>
        <Field label="LinkedIn URL" error={e('linkedinUrl')} htmlFor="c-li"><Input id="c-li" type="url" placeholder="https://" error={errors.linkedinUrl} {...register('linkedinUrl')} /></Field>
        <Field label="Portfolio URL" error={e('portfolioUrl')} htmlFor="c-pf"><Input id="c-pf" type="url" placeholder="https://" error={errors.portfolioUrl} {...register('portfolioUrl')} /></Field>
        {!candidate && (
          <Field label="Applying for" error={e('jobId')} hint="Optional. Creates an application in the Applied stage." className="sm:col-span-2" htmlFor="c-job">
            <Select id="c-job" {...register('jobId')}><option value="">No job yet</option>{jobs.map((j) => <option key={j.id} value={j.id}>{j.title}</option>)}</Select>
          </Field>
        )}
        {serverError && <p className="rounded-lg bg-red-500/10 px-3 py-2 text-sm text-red-500 sm:col-span-2" role="alert">{serverError}</p>}
      </form>
    </Modal>
  )
}
