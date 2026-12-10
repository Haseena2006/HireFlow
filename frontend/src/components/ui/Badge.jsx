import { humanize } from '../../lib/constants'

const TONES = {
  slate: 'bg-slate-500/15 text-slate-500 dark:text-slate-300',
  blue: 'bg-volt-500/15 text-volt-600 dark:text-volt-400',
  purple: 'bg-royal-500/15 text-royal-600 dark:text-royal-300',
  green: 'bg-emerald-500/15 text-emerald-600 dark:text-emerald-400',
  teal: 'bg-teal-500/15 text-teal-600 dark:text-teal-400',
  amber: 'bg-amber-500/15 text-amber-600 dark:text-amber-400',
  red: 'bg-red-500/15 text-red-600 dark:text-red-400',
}
export function Badge({ tone = 'slate', children, className = '' }) {
  return <span className={`inline-flex items-center gap-1 whitespace-nowrap rounded-full px-2.5 py-0.5 text-xs font-semibold ${TONES[tone]} ${className}`}>{children}</span>
}

const STATUS_TONE = {
  DRAFT: 'slate', PUBLISHED: 'green', PAUSED: 'amber', CLOSED: 'red',
  SCHEDULED: 'blue', COMPLETED: 'green', CANCELLED: 'red',
  ADMIN: 'purple', RECRUITER: 'blue', INTERVIEWER: 'teal',
  PENDING: 'amber', APPROVED: 'green', REJECTED: 'red', DISABLED: 'slate',
  STRONG_YES: 'green', YES: 'teal', MAYBE: 'amber', NO: 'red',
}
export function StatusBadge({ value }) {
  return <Badge tone={STATUS_TONE[value] || 'slate'}>{humanize(value)}</Badge>
}

export function StageBadge({ stage }) {
  if (!stage) return null
  const color = stage.color || '#64748b'
  return (
    <span className="inline-flex items-center gap-1.5 whitespace-nowrap rounded-full px-2.5 py-0.5 text-xs font-semibold" style={{ background: `${color}26`, color }}>
      <span className="h-1.5 w-1.5 rounded-full" style={{ background: color }} />
      {stage.name}
    </span>
  )
}
