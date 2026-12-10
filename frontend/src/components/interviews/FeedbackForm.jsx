import { useState } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import StarRating from '../ui/StarRating'
import { Field, Textarea } from '../ui/Field'
import { feedbackSchema } from '../../lib/schemas'
import { RECOMMENDATIONS } from '../../lib/constants'
import { applyFieldErrors, errorMessage } from '../../lib/errors'
import { interviewsApi } from '../../api/interviews'
import { useToast } from '../../context/ToastContext'

const RATINGS = [
  ['technicalRating', 'Technical skills'],
  ['communicationRating', 'Communication'],
  ['problemSolvingRating', 'Problem solving'],
  ['overallRating', 'Overall'],
]

export default function FeedbackForm({ interviewId, onSubmitted }) {
  const toast = useToast()
  const [serverError, setServerError] = useState(null)
  const { control, register, handleSubmit, setError, formState: { errors, isSubmitting } } = useForm({
    resolver: zodResolver(feedbackSchema),
    defaultValues: { technicalRating: 0, communicationRating: 0, problemSolvingRating: 0, overallRating: 0, strengths: '', improvements: '', recommendation: undefined },
  })

  const onSubmit = async (v) => {
    setServerError(null)
    try {
      const fb = await interviewsApi.submitFeedback(interviewId, { ...v, strengths: v.strengths || null, improvements: v.improvements || null })
      toast.success('Feedback submitted')
      onSubmitted?.(fb)
    } catch (err) {
      if (!applyFieldErrors(err, setError)) setServerError(errorMessage(err))
    }
  }

  return (
    <form onSubmit={handleSubmit(onSubmit)} className="space-y-5" noValidate aria-label="Interview feedback">
      <div className="grid gap-4 sm:grid-cols-2">
        {RATINGS.map(([name, text]) => (
          <Field key={name} label={text} error={errors[name]?.message}>
            <Controller control={control} name={name} render={({ field }) => <StarRating label={text} value={field.value} onChange={field.onChange} />} />
          </Field>
        ))}
      </div>
      <Field label="Strengths" htmlFor="strengths" error={errors.strengths?.message}><Textarea id="strengths" rows={3} {...register('strengths')} /></Field>
      <Field label="Areas for improvement" htmlFor="improvements" error={errors.improvements?.message}><Textarea id="improvements" rows={3} {...register('improvements')} /></Field>
      <Field label="Recommendation" error={errors.recommendation?.message}>
        <div className="flex flex-wrap gap-2" role="radiogroup" aria-label="Recommendation">
          {RECOMMENDATIONS.map((r) => (
            <label key={r.value} className="cursor-pointer">
              <input type="radio" value={r.value} className="peer sr-only" {...register('recommendation')} />
              <span className="btn-secondary peer-checked:!border-royal-500 peer-checked:bg-royal-500/15 peer-focus-visible:ring-2 peer-focus-visible:ring-royal-500">{r.label}</span>
            </label>
          ))}
        </div>
      </Field>
      {serverError && <p className="rounded-lg bg-red-500/10 px-3 py-2 text-sm text-red-500" role="alert">{serverError}</p>}
      <button className="btn-primary" disabled={isSubmitting}>{isSubmitting ? 'Submitting…' : 'Submit feedback'}</button>
    </form>
  )
}
