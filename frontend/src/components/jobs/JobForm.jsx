import { useEffect, useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import Modal from '../ui/Modal'
import { Field, Input, Select, Textarea } from '../ui/Field'
import { jobSchema } from '../../lib/schemas'
import { EMPLOYMENT_TYPES, EXPERIENCE_LEVELS } from '../../lib/constants'
import { applyFieldErrors, errorMessage } from '../../lib/errors'
import { jobsApi } from '../../api/jobs'
import { usersApi } from '../../api/users'
import { useAuth } from '../../context/AuthContext'
import { useToast } from '../../context/ToastContext'
import { parseSkills } from '../../lib/format'

const EMPTY = {
  title: '', department: '', location: '', employmentType: 'FULL_TIME', experienceLevel: 'MID',
  salaryMin: '', salaryMax: '', salaryCurrency: 'INR', description: '', requiredSkills: '',
  responsibilities: '', requirements: '', closingDate: '', recruiterId: '',
}

const toForm = (job) => job ? {
  ...EMPTY, ...job,
  salaryMin: job.salaryMin ?? '', salaryMax: job.salaryMax ?? '',
  requiredSkills: (job.requiredSkills || []).join(', '),
  responsibilities: job.responsibilities || '', requirements: job.requirements || '',
  closingDate: job.closingDate || '', recruiterId: job.recruiter?.id ? String(job.recruiter.id) : '',
} : EMPTY

export default function JobForm({ open, job, onClose, onSaved }) {
  const { user } = useAuth()
  const toast = useToast()
  const [serverError, setServerError] = useState(null)
  const [recruiters, setRecruiters] = useState([])
  const { register, handleSubmit, reset, setError, formState: { errors, isSubmitting } } = useForm({
    resolver: zodResolver(jobSchema),
    defaultValues: toForm(job),
  })

  useEffect(() => { if (open) { reset(toForm(job)); setServerError(null) } }, [open, job, reset])
  useEffect(() => {
    if (open && user.role === 'ADMIN') usersApi.lookup('RECRUITER').then(setRecruiters).catch(() => {})
  }, [open, user.role])

  const onSubmit = async (v) => {
    setServerError(null)
    const body = {
      title: v.title, department: v.department, location: v.location,
      employmentType: v.employmentType, experienceLevel: v.experienceLevel,
      salaryMin: v.salaryMin, salaryMax: v.salaryMax, salaryCurrency: v.salaryCurrency,
      description: v.description, requiredSkills: parseSkills(v.requiredSkills),
      responsibilities: v.responsibilities || null, requirements: v.requirements || null,
      closingDate: v.closingDate || null,
    }
    if (user.role === 'ADMIN' && v.recruiterId) body.recruiterId = Number(v.recruiterId)
    try {
      const saved = job ? await jobsApi.update(job.id, body) : await jobsApi.create(body)
      toast.success(job ? 'Job saved' : 'Job created as draft')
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
      size="lg"
      title={job ? 'Edit job' : 'Create job'}
      description={job ? undefined : 'New jobs start as drafts. Publish when you are ready to accept applications.'}
      footer={
        <>
          <button type="button" className="btn-secondary" onClick={onClose}>Cancel</button>
          <button type="submit" form="job-form" className="btn-primary" disabled={isSubmitting}>{isSubmitting ? 'Saving…' : job ? 'Save changes' : 'Create job'}</button>
        </>
      }
    >
      <form id="job-form" onSubmit={handleSubmit(onSubmit)} className="grid gap-4 sm:grid-cols-2" noValidate>
        <Field label="Job title" error={e('title')} className="sm:col-span-2" htmlFor="title"><Input id="title" error={errors.title} {...register('title')} /></Field>
        <Field label="Department" error={e('department')} htmlFor="department"><Input id="department" error={errors.department} {...register('department')} /></Field>
        <Field label="Location" error={e('location')} htmlFor="location"><Input id="location" error={errors.location} {...register('location')} /></Field>
        <Field label="Employment type" error={e('employmentType')} htmlFor="employmentType">
          <Select id="employmentType" {...register('employmentType')}>{EMPLOYMENT_TYPES.map((t) => <option key={t.value} value={t.value}>{t.label}</option>)}</Select>
        </Field>
        <Field label="Experience level" error={e('experienceLevel')} htmlFor="experienceLevel">
          <Select id="experienceLevel" {...register('experienceLevel')}>{EXPERIENCE_LEVELS.map((t) => <option key={t.value} value={t.value}>{t.label}</option>)}</Select>
        </Field>
        <div className="grid grid-cols-[1fr_1fr_6rem] gap-3 sm:col-span-2">
          <Field label="Salary min" error={e('salaryMin')} htmlFor="salaryMin"><Input id="salaryMin" type="number" min="0" step="1000" error={errors.salaryMin} {...register('salaryMin')} /></Field>
          <Field label="Salary max" error={e('salaryMax')} htmlFor="salaryMax"><Input id="salaryMax" type="number" min="0" step="1000" error={errors.salaryMax} {...register('salaryMax')} /></Field>
          <Field label="Currency" error={e('salaryCurrency')} htmlFor="salaryCurrency"><Input id="salaryCurrency" maxLength={3} error={errors.salaryCurrency} {...register('salaryCurrency')} /></Field>
        </div>
        <Field label="Closing date" error={e('closingDate')} htmlFor="closingDate"><Input id="closingDate" type="date" error={errors.closingDate} {...register('closingDate')} /></Field>
        {user.role === 'ADMIN' && (
          <Field label="Recruiter" error={e('recruiterId')} htmlFor="recruiterId">
            <Select id="recruiterId" {...register('recruiterId')}>
              <option value="">Assign to me</option>
              {recruiters.map((r) => <option key={r.id} value={r.id}>{r.fullName}</option>)}
            </Select>
          </Field>
        )}
        <Field label="Description" error={e('description')} className="sm:col-span-2" htmlFor="description"><Textarea id="description" error={errors.description} {...register('description')} /></Field>
        <Field label="Required skills" error={e('requiredSkills')} hint="Separate skills with commas, for example Java, Spring Boot, SQL." className="sm:col-span-2" htmlFor="requiredSkills"><Input id="requiredSkills" error={errors.requiredSkills} {...register('requiredSkills')} /></Field>
        <Field label="Responsibilities" error={e('responsibilities')} className="sm:col-span-2" htmlFor="responsibilities"><Textarea id="responsibilities" rows={3} {...register('responsibilities')} /></Field>
        <Field label="Requirements" error={e('requirements')} className="sm:col-span-2" htmlFor="requirements"><Textarea id="requirements" rows={3} {...register('requirements')} /></Field>
        {serverError && <p className="rounded-lg bg-red-500/10 px-3 py-2 text-sm text-red-500 sm:col-span-2" role="alert">{serverError}</p>}
      </form>
    </Modal>
  )
}
