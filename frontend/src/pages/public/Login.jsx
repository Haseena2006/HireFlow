import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate, useSearchParams } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Eye, EyeOff, Loader2 } from 'lucide-react'
import AuthShell from './AuthShell'
import { Field, Input } from '../../components/ui/Field'
import { useAuth } from '../../context/AuthContext'
import { loginSchema } from '../../lib/schemas'
import { errorMessage } from '../../lib/errors'

const DEMO = [
  { label: 'Admin', email: 'admin@hireflow.dev' },
  { label: 'Recruiter', email: 'recruiter1@hireflow.dev' },
  { label: 'Interviewer', email: 'interviewer1@hireflow.dev' },
]
const DEMO_PASSWORD = 'Demo@12345'

export default function Login() {
  const { login, user } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [params] = useSearchParams()
  const [serverError, setServerError] = useState(null)
  const [show, setShow] = useState(false)
  const { register, handleSubmit, setValue, formState: { errors, isSubmitting } } = useForm({
    resolver: zodResolver(loginSchema),
    defaultValues: { email: '', password: '' },
  })

  const onSubmit = async (values) => {
    setServerError(null)
    try {
      await login(values.email, values.password)
      navigate(location.state?.from?.startsWith('/app') ? location.state.from : '/app/dashboard', { replace: true })
    } catch (err) {
      setServerError(errorMessage(err, 'Could not sign you in.'))
    }
  }

  if (user) return <Navigate to={location.state?.from?.startsWith('/app') ? location.state.from : '/app/dashboard'} replace />

  return (
    <AuthShell
      title="Welcome back"
      subtitle="Log in to continue to your hiring workspace."
      footer={<>New to HireFlow? <Link to="/register" className="font-semibold text-royal-500 hover:underline">Create an account</Link></>}
    >
      {params.get('expired') && <p className="mb-4 rounded-lg bg-amber-500/15 px-3 py-2 text-sm text-amber-600 dark:text-amber-400" role="status">Your session ended. Log in again to continue.</p>}
      {params.get('registered') && <p className="mb-4 rounded-lg bg-emerald-500/15 px-3 py-2 text-sm text-emerald-600 dark:text-emerald-400" role="status">Account created. You can log in now.</p>}
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        <Field label="Email" error={errors.email?.message} htmlFor="email">
          <Input id="email" type="email" autoComplete="email" placeholder="you@company.com" error={errors.email} {...register('email')} />
        </Field>
        <Field label="Password" error={errors.password?.message} htmlFor="password">
          <div className="relative">
            <Input id="password" type={show ? 'text' : 'password'} autoComplete="current-password" error={errors.password} {...register('password')} />
            <button type="button" onClick={() => setShow((s) => !s)} className="text-muted absolute right-2 top-1/2 -translate-y-1/2 p-1" aria-label={show ? 'Hide password' : 'Show password'}>
              {show ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
            </button>
          </div>
        </Field>
        {serverError && <p className="rounded-lg bg-red-500/10 px-3 py-2 text-sm text-red-500" role="alert">{serverError}</p>}
        <button className="btn-primary w-full !py-2.5" disabled={isSubmitting}>
          {isSubmitting && <Loader2 className="h-4 w-4 animate-spin" />}Log in
        </button>
      </form>

      {import.meta.env.DEV && (
        <div className="mt-6 rounded-xl border border-dashed hairline p-3">
          <p className="text-muted mb-2 text-xs font-semibold">Demo accounts (development only)</p>
          <div className="flex flex-wrap gap-2">
            {DEMO.map((d) => (
              <button key={d.email} type="button" className="btn-secondary !px-3 !py-1.5 !text-xs" onClick={() => { setValue('email', d.email); setValue('password', DEMO_PASSWORD) }}>
                {d.label}
              </button>
            ))}
          </div>
        </div>
      )}
    </AuthShell>
  )
}
