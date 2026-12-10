export const cn = (...parts) => parts.filter(Boolean).join(' ')

const dateFmt = new Intl.DateTimeFormat('en-IN', { day: '2-digit', month: 'short', year: 'numeric' })
const dateTimeFmt = new Intl.DateTimeFormat('en-IN', { day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' })

export function formatDate(value) {
  if (!value) return '—'
  const d = new Date(value.length === 10 ? `${value}T00:00:00` : value)
  return Number.isNaN(d.getTime()) ? '—' : dateFmt.format(d)
}
export function formatDateTime(value) {
  if (!value) return '—'
  const d = new Date(value)
  return Number.isNaN(d.getTime()) ? '—' : dateTimeFmt.format(d)
}
export function formatTime(t) {
  return t ? t.slice(0, 5) : ''
}
export function formatDuration(seconds) {
  if (seconds == null) return '—'
  const s = Math.max(0, Math.floor(seconds))
  const d = Math.floor(s / 86400)
  const h = Math.floor((s % 86400) / 3600)
  const m = Math.floor((s % 3600) / 60)
  if (d > 0) return h > 0 ? `${d}d ${h}h` : `${d}d`
  if (h > 0) return `${h}h ${m}m`
  return `${m}m`
}
export function formatDays(seconds) {
  if (seconds == null) return '—'
  const d = Math.floor(seconds / 86400)
  return d <= 0 ? 'Today' : d === 1 ? '1 day' : `${d} days`
}
export function formatSalary(job) {
  if (!job || (job.salaryMin == null && job.salaryMax == null)) return 'Not disclosed'
  const cur = job.salaryCurrency || 'INR'
  const f = (n) => new Intl.NumberFormat('en-IN', { maximumFractionDigits: 0 }).format(n)
  if (job.salaryMin != null && job.salaryMax != null) return `${cur} ${f(job.salaryMin)} – ${f(job.salaryMax)}`
  return `${cur} ${f(job.salaryMin ?? job.salaryMax)}`
}
export const initials = (name = '') =>
  name.split(/\s+/).filter(Boolean).slice(0, 2).map((p) => p[0]?.toUpperCase()).join('') || '?'

export function timeAgo(value) {
  if (!value) return ''
  const diff = (Date.now() - new Date(value).getTime()) / 1000
  if (diff < 60) return 'just now'
  if (diff < 3600) return `${Math.floor(diff / 60)}m ago`
  if (diff < 86400) return `${Math.floor(diff / 3600)}h ago`
  if (diff < 86400 * 7) return `${Math.floor(diff / 86400)}d ago`
  return formatDate(value)
}
export const toIsoDate = (d) => {
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}
export const parseSkills = (text) =>
  (text || '').split(',').map((s) => s.trim()).filter(Boolean)
