import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import PageHeader from '../components/ui/PageHeader'
import Avatar from '../components/ui/Avatar'
import { Field, Input } from '../components/ui/Field'
import { StatusBadge } from '../components/ui/Badge'
import { useAuth } from '../context/AuthContext'
import { useToast } from '../context/ToastContext'
import { authApi } from '../api/auth'
import { changePasswordSchema } from '../lib/schemas'
import { applyFieldErrors, errorMessage } from '../lib/errors'
import { formatDateTime } from '../lib/format'

const profileSchema = z.object({ fullName: z.string().trim().min(2, 'Enter your full name').max(120) })

export default function Profile() {
  const { user, setUser, clear } = useAuth()
  const toast = useToast()
  const navigate = useNavigate()
  const [pwError, setPwError] = useState(null)

  const profile = useForm({ resolver: zodResolver(profileSchema), defaultValues: { fullName: user.fullName } })
  const pw = useForm({ resolver: zodResolver(changePasswordSchema), defaultValues: { currentPassword: '', newPassword: '', confirm: '' } })

  const saveProfile = async (v) => {
    try { setUser(await authApi.updateMe(v)); toast.success('Profile saved') }
    catch (e) { if (!applyFieldErrors(e, profile.setError)) toast.error(errorMessage(e)) }
  }
  const changePw = async (v) => {
    setPwError(null)
    try {
      await authApi.changePassword({ currentPassword: v.currentPassword, newPassword: v.newPassword })
      toast.success('Password changed. Log in again with your new password.')
      clear()
      navigate('/login', { replace: true })
    } catch (e) { if (!applyFieldErrors(e, pw.setError)) setPwError(errorMessage(e)) }
  }

  return (
    <>
      <PageHeader title="Profile" subtitle="Your account details and password." />
      <div className="grid gap-5 lg:grid-cols-2">
        <section className="surface rounded-2xl p-5 shadow-card">
          <div className="mb-5 flex items-center gap-4">
            <Avatar name={user.fullName} size="lg" />
            <div><p className="text-lg font-bold">{user.fullName}</p><p className="text-muted text-sm">{user.email}</p><div className="mt-1"><StatusBadge value={user.role} /></div></div>
          </div>
          <form onSubmit={profile.handleSubmit(saveProfile)} className="space-y-4" noValidate>
            <Field label="Full name" error={profile.formState.errors.fullName?.message} htmlFor="fullName"><Input id="fullName" error={profile.formState.errors.fullName} {...profile.register('fullName')} /></Field>
            <p className="text-muted text-xs">Last login: {formatDateTime(user.lastLoginAt)}</p>
            <button className="btn-primary" disabled={profile.formState.isSubmitting}>Save changes</button>
          </form>
        </section>
        <section className="surface rounded-2xl p-5 shadow-card">
          <h2 className="mb-1 text-lg font-bold">Change password</h2>
          <p className="text-muted mb-4 text-sm">You will be logged out on every device after changing it.</p>
          <form onSubmit={pw.handleSubmit(changePw)} className="space-y-4" noValidate>
            <Field label="Current password" error={pw.formState.errors.currentPassword?.message} htmlFor="currentPassword"><Input id="currentPassword" type="password" autoComplete="current-password" error={pw.formState.errors.currentPassword} {...pw.register('currentPassword')} /></Field>
            <Field label="New password" error={pw.formState.errors.newPassword?.message} hint="At least 8 characters with a letter and a number." htmlFor="newPassword"><Input id="newPassword" type="password" autoComplete="new-password" error={pw.formState.errors.newPassword} {...pw.register('newPassword')} /></Field>
            <Field label="Confirm new password" error={pw.formState.errors.confirm?.message} htmlFor="confirm"><Input id="confirm" type="password" autoComplete="new-password" error={pw.formState.errors.confirm} {...pw.register('confirm')} /></Field>
            {pwError && <p className="rounded-lg bg-red-500/10 px-3 py-2 text-sm text-red-500" role="alert">{pwError}</p>}
            <button className="btn-primary" disabled={pw.formState.isSubmitting}>Change password</button>
          </form>
        </section>
      </div>
    </>
  )
}
