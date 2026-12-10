import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { CheckCircle2, Loader2 } from 'lucide-react'
import AuthShell from './AuthShell'
import { Field, Input, Select } from '../../components/ui/Field'
import { authApi } from '../../api/auth'
import { registerSchema } from '../../lib/schemas'
import { applyFieldErrors, errorMessage } from '../../lib/errors'

export default function Register() {
  const [serverError, setServerError] = useState(null)
  const [result, setResult] = useState(null)
  const { register, handleSubmit, setError, formState: { errors, isSubmitting } } = useForm({
    resolver: zodResolver(registerSchema),
    defaultValues: { fullName: '', email: '', password: '', role: 'RECRUITER' },
  })

  const onSubmit = async (values) => {
    setServerError(null)
    try {
      setResult(await authApi.register(values))
    } catch (err) {
      if (!applyFieldErrors(err, setError)) setServerError(errorMessage(err))
    }
  }

  if (result) {
    return (
      <AuthShell title={result.approved ? 'Account created' : 'Registration pending approval'} subtitle={result.approved ? 'One more step.' : 'Your request has been sent to an administrator.'}>
        <div className="surface rounded-2xl p-6 text-center">
          <CheckCircle2 className="mx-auto h-10 w-10 text-emerald-500" />
          <p className="mt-3 text-sm font-semibold">
            {result.user?.email}
          </p>
          <span className={`mt-2 inline-flex rounded-full px-2.5 py-0.5 text-xs font-semibold ${result.approved ? 'bg-emerald-500/15 text-emerald-600 dark:text-emerald-400' : 'bg-amber-500/15 text-amber-600 dark:text-amber-400'}`}>
            {result.approved ? 'Approved' : 'Pending administrator approval'}
          </span>
          <p className="text-muted mt-3 text-sm">
            {result.message || (result.approved ? 'Your account is ready.' : 'An administrator needs to approve your account before you can log in.')}
          </p>
          <Link to={result.approved ? '/login?registered=1' : '/login'} className="btn-primary mt-5">Go to log in</Link>
        </div>
      </AuthShell>
    )
  }

  return (
    <AuthShell
      title="Create your account"
      subtitle="Join your team's hiring workspace."
      footer={<>Already have an account? <Link to="/login" className="font-semibold text-royal-500 hover:underline">Log in</Link></>}
    >
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        <Field label="Full name" error={errors.fullName?.message} htmlFor="fullName"><Input id="fullName" autoComplete="name" error={errors.fullName} {...register('fullName')} /></Field>
        <Field label="Work email" error={errors.email?.message} htmlFor="email"><Input id="email" type="email" autoComplete="email" error={errors.email} {...register('email')} /></Field>
        <Field label="Password" error={errors.password?.message} hint="At least 8 characters with a letter and a number." htmlFor="password">
          <Input id="password" type="password" autoComplete="new-password" error={errors.password} {...register('password')} />
        </Field>
        <Field label="I will use HireFlow as" error={errors.role?.message} hint="Administrators are created by an existing admin." htmlFor="role">
          <Select id="role" {...register('role')}>
            <option value="RECRUITER">Recruiter – manage jobs, candidates and interviews</option>
            <option value="INTERVIEWER">Interviewer – run interviews and give feedback</option>
          </Select>
        </Field>
        {serverError && <p className="rounded-lg bg-red-500/10 px-3 py-2 text-sm text-red-500" role="alert">{serverError}</p>}
        <button className="btn-primary w-full !py-2.5" disabled={isSubmitting}>
          {isSubmitting && <Loader2 className="h-4 w-4 animate-spin" />}Create account
        </button>
      </form>
    </AuthShell>
  )
}
