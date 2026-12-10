import { motion } from 'framer-motion'
import { useCountUp } from '../../hooks/useCountUp'

export default function KpiCard({ label, value, suffix = '', decimals = 0, icon: Icon, accent = 'from-royal-500 to-volt-500', hint, index = 0 }) {
  const isNum = typeof value === 'number' && Number.isFinite(value)
  const counted = useCountUp(isNum ? value : 0)
  const display = isNum ? counted.toFixed(decimals) : '—'
  return (
    <motion.div
      initial={{ opacity: 0, y: 12 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ delay: index * 0.04, duration: 0.3 }}
      className="surface relative overflow-hidden rounded-2xl p-4 shadow-card"
      data-testid="kpi-card"
    >
      <div className={`absolute -right-6 -top-6 h-20 w-20 rounded-full bg-gradient-to-br opacity-20 blur-xl ${accent}`} />
      <div className="flex items-start justify-between">
        <p className="text-muted text-sm font-medium">{label}</p>
        {Icon && <span className={`grid h-8 w-8 place-items-center rounded-lg bg-gradient-to-br text-white ${accent}`}><Icon className="h-4 w-4" /></span>}
      </div>
      <p className="font-display mt-3 text-3xl font-extrabold tabular-nums" aria-label={`${label}: ${isNum ? value : 'not available'}${suffix}`}>
        {display}<span className="text-muted ml-0.5 text-lg font-bold">{isNum ? suffix : ''}</span>
      </p>
      {hint && <p className="text-muted mt-1 text-xs">{hint}</p>}
    </motion.div>
  )
}
