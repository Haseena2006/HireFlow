import { useEffect, useState } from 'react'
import { Check } from 'lucide-react'
import PageHeader from '../../components/ui/PageHeader'
import { SkeletonRows } from '../../components/ui/Skeleton'
import { ErrorState } from '../../components/ui/States'
import { useAsync } from '../../hooks/useAsync'
import { stagesApi } from '../../api/stages'
import { useToast } from '../../context/ToastContext'
import { errorMessage } from '../../lib/errors'

const LOCKED = ['APPLIED', 'REJECTED', 'HIRED']

function StageRow({ stage, onSaved }) {
  const toast = useToast()
  const [form, setForm] = useState(stage)
  const [busy, setBusy] = useState(false)
  useEffect(() => setForm(stage), [stage])
  const dirty = JSON.stringify(form) !== JSON.stringify(stage)
  const set = (k, v) => setForm((f) => ({ ...f, [k]: v }))

  const save = async () => {
    setBusy(true)
    try {
      await stagesApi.update(stage.id, { name: form.name.trim(), color: form.color, displayOrder: Number(form.displayOrder), active: form.active })
      toast.success(`${form.name} saved`); onSaved()
    } catch (e) { toast.error(errorMessage(e)) } finally { setBusy(false) }
  }
  return (
    <tr className="border-b hairline last:border-0">
      <td className="px-4 py-3 text-xs font-semibold text-muted">{stage.code}</td>
      <td className="px-3"><input className="input" value={form.name} onChange={(e) => set('name', e.target.value)} aria-label={`${stage.code} name`} maxLength={60} /></td>
      <td className="px-3"><input type="color" value={form.color} onChange={(e) => set('color', e.target.value)} className="h-9 w-12 cursor-pointer rounded border hairline bg-transparent" aria-label={`${stage.code} color`} /></td>
      <td className="px-3"><input type="number" min="1" className="input !w-20" value={form.displayOrder} onChange={(e) => set('displayOrder', e.target.value)} aria-label={`${stage.code} order`} /></td>
      <td className="px-3"><label className="flex items-center gap-2 text-sm"><input type="checkbox" className="accent-royal-500" checked={form.active} disabled={LOCKED.includes(stage.code)} onChange={(e) => set('active', e.target.checked)} />Active</label></td>
      <td className="px-3 text-right"><button className="btn-primary !py-1.5" disabled={!dirty || busy || !form.name.trim()} onClick={save}><Check className="h-4 w-4" />Save</button></td>
    </tr>
  )
}

export default function Settings() {
  const { data, loading, error, reload } = useAsync(() => stagesApi.list(), [])
  return (
    <>
      <PageHeader title="Settings" subtitle="Configure the recruitment stages used on the pipeline board." />
      <section className="surface rounded-2xl shadow-card">
        <div className="border-b hairline px-5 py-4">
          <h2 className="text-lg font-bold">Recruitment stages</h2>
          <p className="text-muted text-sm">Rename, recolor and reorder stages. Stage codes are fixed so analytics stay consistent. Applied, Rejected and Hired cannot be deactivated.</p>
        </div>
        {error && <ErrorState message={error} onRetry={reload} />}
        {loading && !data && <div className="p-4"><SkeletonRows rows={7} /></div>}
        {data && (
          <div className="scroll-thin overflow-x-auto">
            <table className="w-full min-w-[720px] text-sm">
              <thead><tr className="text-muted border-b hairline text-left text-xs"><th className="px-4 py-3 font-semibold">Code</th><th className="px-3 font-semibold">Display name</th><th className="px-3 font-semibold">Color</th><th className="px-3 font-semibold">Order</th><th className="px-3 font-semibold">Status</th><th /></tr></thead>
              <tbody>{data.map((s) => <StageRow key={s.id} stage={s} onSaved={reload} />)}</tbody>
            </table>
          </div>
        )}
      </section>
    </>
  )
}
