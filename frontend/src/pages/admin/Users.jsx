import { useEffect, useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { KeyRound, Pencil, Plus, UserCog } from 'lucide-react'
import PageHeader from '../../components/ui/PageHeader'
import SearchInput from '../../components/ui/SearchInput'
import Pagination from '../../components/ui/Pagination'
import Modal from '../../components/ui/Modal'
import Avatar from '../../components/ui/Avatar'
import { Badge, StatusBadge } from '../../components/ui/Badge'
import { Field, Input, Select } from '../../components/ui/Field'
import { SkeletonRows } from '../../components/ui/Skeleton'
import { EmptyState, ErrorState } from '../../components/ui/States'
import { useAsync } from '../../hooks/useAsync'
import { useDebounce } from '../../hooks/useDebounce'
import { usersApi } from '../../api/users'
import { useAuth } from '../../context/AuthContext'
import { useToast } from '../../context/ToastContext'
import { passwordRule } from '../../lib/schemas'
import { applyFieldErrors, errorMessage } from '../../lib/errors'
import { formatDate } from '../../lib/format'

const createSchema = z.object({
  fullName: z.string().trim().min(2, 'Enter the full name'),
  email: z.string().trim().email('Enter a valid email address'),
  password: passwordRule,
  role: z.enum(['ADMIN', 'RECRUITER', 'INTERVIEWER']),
  enabled: z.boolean(),
})
const editSchema = z.object({
  fullName: z.string().trim().min(2, 'Enter the full name'),
  role: z.enum(['ADMIN', 'RECRUITER', 'INTERVIEWER']),
  enabled: z.boolean(),
})
const resetSchema = z.object({ newPassword: passwordRule })

function UserModal({ open, user, onClose, onSaved }) {
  const toast = useToast()
  const [serverError, setServerError] = useState(null)
  const editing = Boolean(user)
  const { register, handleSubmit, reset, setError, formState: { errors, isSubmitting } } = useForm({
    resolver: zodResolver(editing ? editSchema : createSchema),
    defaultValues: { fullName: '', email: '', password: '', role: 'RECRUITER', enabled: true },
  })
  useEffect(() => {
    if (open) { setServerError(null); reset(user ? { fullName: user.fullName, role: user.role, enabled: user.enabled } : { fullName: '', email: '', password: '', role: 'RECRUITER', enabled: true }) }
  }, [open, user, reset])

  const onSubmit = async (v) => {
    try {
      if (editing) await usersApi.update(user.id, { fullName: v.fullName, role: v.role, enabled: v.enabled })
      else await usersApi.create(v)
      toast.success(editing ? 'User saved' : 'User created')
      onSaved(); onClose()
    } catch (err) { if (!applyFieldErrors(err, setError)) setServerError(errorMessage(err)) }
  }
  return (
    <Modal open={open} onClose={onClose} title={editing ? 'Edit user' : 'Create user'} size="sm"
      footer={<><button className="btn-secondary" onClick={onClose}>Cancel</button><button className="btn-primary" type="submit" form="user-form" disabled={isSubmitting}>{editing ? 'Save changes' : 'Create user'}</button></>}>
      <form id="user-form" onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        <Field label="Full name" error={errors.fullName?.message} htmlFor="u-name"><Input id="u-name" error={errors.fullName} {...register('fullName')} /></Field>
        {!editing && <Field label="Email" error={errors.email?.message} htmlFor="u-email"><Input id="u-email" type="email" error={errors.email} {...register('email')} /></Field>}
        {!editing && <Field label="Temporary password" error={errors.password?.message} hint="At least 8 characters with a letter and a number." htmlFor="u-pw"><Input id="u-pw" type="password" autoComplete="new-password" error={errors.password} {...register('password')} /></Field>}
        <Field label="Role" error={errors.role?.message} htmlFor="u-role"><Select id="u-role" {...register('role')}><option value="ADMIN">Admin</option><option value="RECRUITER">Recruiter</option><option value="INTERVIEWER">Interviewer</option></Select></Field>
        <label className="flex items-center gap-2 text-sm"><input type="checkbox" className="accent-royal-500" {...register('enabled')} />Account is active and can log in</label>
        {serverError && <p className="rounded-lg bg-red-500/10 px-3 py-2 text-sm text-red-500" role="alert">{serverError}</p>}
      </form>
    </Modal>
  )
}

function ResetModal({ user, onClose }) {
  const toast = useToast()
  const { register, handleSubmit, reset, setError, formState: { errors, isSubmitting } } = useForm({ resolver: zodResolver(resetSchema), defaultValues: { newPassword: '' } })
  useEffect(() => { reset({ newPassword: '' }) }, [user, reset])
  const onSubmit = async (v) => {
    try { await usersApi.resetPassword(user.id, v.newPassword); toast.success('Password reset'); onClose() }
    catch (err) { if (!applyFieldErrors(err, setError)) toast.error(errorMessage(err)) }
  }
  return (
    <Modal open={Boolean(user)} onClose={onClose} size="sm" title="Reset password" description={user?.fullName}
      footer={<><button className="btn-secondary" onClick={onClose}>Cancel</button><button className="btn-primary" type="submit" form="reset-form" disabled={isSubmitting}>Reset password</button></>}>
      <form id="reset-form" onSubmit={handleSubmit(onSubmit)} noValidate>
        <Field label="New password" error={errors.newPassword?.message} hint="The user will be logged out everywhere." htmlFor="r-pw"><Input id="r-pw" type="password" autoComplete="new-password" error={errors.newPassword} {...register('newPassword')} /></Field>
      </form>
    </Modal>
  )
}

export default function Users() {
  const { user: me } = useAuth()
  const [q, setQ] = useState('')
  const [role, setRole] = useState('')
  const [enabled, setEnabled] = useState('')
  const [page, setPage] = useState(0)
  const [modal, setModal] = useState({ open: false, user: null })
  const [resetFor, setResetFor] = useState(null)
  const dq = useDebounce(q)
  useEffect(() => setPage(0), [dq, role, enabled])
  const { data, loading, error, reload } = useAsync(() => usersApi.list({ q: dq, role, enabled, page, size: 10, sort: 'createdAt,desc' }), [dq, role, enabled, page])

  return (
    <>
      <PageHeader title="Users" subtitle="Approve new accounts and manage roles."
        actions={<button className="btn-primary" onClick={() => setModal({ open: true, user: null })}><Plus className="h-4 w-4" />Create user</button>} />
      <div className="mb-5 grid gap-3 sm:grid-cols-[2fr_1fr_1fr]">
        <SearchInput value={q} onChange={setQ} placeholder="Search name or email" />
        <select className="input" value={role} onChange={(e) => setRole(e.target.value)} aria-label="Filter by role"><option value="">All roles</option><option value="ADMIN">Admin</option><option value="RECRUITER">Recruiter</option><option value="INTERVIEWER">Interviewer</option></select>
        <select className="input" value={enabled} onChange={(e) => setEnabled(e.target.value)} aria-label="Filter by status"><option value="">All accounts</option><option value="true">Active</option><option value="false">Pending or disabled</option></select>
      </div>
      <div className="surface rounded-2xl shadow-card">
        {error && <ErrorState message={error} onRetry={reload} />}
        {loading && !data && <div className="p-4"><SkeletonRows rows={6} /></div>}
        {data?.content?.length === 0 && <EmptyState icon={UserCog} title="No users found" message="Try a different search or filter." />}
        {data?.content?.length > 0 && (
          <div className="scroll-thin overflow-x-auto">
            <table className="w-full min-w-[720px] text-sm">
              <thead><tr className="text-muted border-b hairline text-left text-xs"><th className="px-4 py-3 font-semibold">User</th><th className="px-3 font-semibold">Role</th><th className="px-3 font-semibold">Status</th><th className="px-3 font-semibold">Joined</th><th className="px-3 text-right font-semibold">Actions</th></tr></thead>
              <tbody>
                {data.content.map((u) => (
                  <tr key={u.id} className="border-b hairline last:border-0 hover:bg-royal-500/5">
                    <td className="px-4 py-3"><div className="flex items-center gap-3"><Avatar name={u.fullName} /><div><p className="font-semibold">{u.fullName}{u.id === me.id && <span className="text-muted ml-1 text-xs">(you)</span>}</p><p className="text-muted text-xs">{u.email}</p></div></div></td>
                    <td className="px-3"><StatusBadge value={u.role} /></td>
                    <td className="px-3">{u.enabled ? <Badge tone="green">Active</Badge> : <Badge tone="amber">Pending or disabled</Badge>}</td>
                    <td className="px-3 whitespace-nowrap">{formatDate(u.createdAt)}</td>
                    <td className="px-3 text-right">
                      <button className="btn-ghost !p-2" onClick={() => setModal({ open: true, user: u })} aria-label={`Edit ${u.fullName}`} title="Edit"><Pencil className="h-4 w-4" /></button>
                      <button className="btn-ghost !p-2" onClick={() => setResetFor(u)} aria-label={`Reset password for ${u.fullName}`} title="Reset password"><KeyRound className="h-4 w-4" /></button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
      {data && <Pagination page={data.page} size={data.size} totalPages={data.totalPages} totalElements={data.totalElements} onPage={setPage} />}
      <UserModal open={modal.open} user={modal.user} onClose={() => setModal({ open: false, user: null })} onSaved={reload} />
      <ResetModal user={resetFor} onClose={() => setResetFor(null)} />
    </>
  )
}
