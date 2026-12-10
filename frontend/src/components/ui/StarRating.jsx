import { Star } from 'lucide-react'

/** Accessible 1–5 star input. Pass readOnly to display only. */
export default function StarRating({ value = 0, onChange, readOnly = false, label = 'Rating', size = 'md' }) {
  const sz = size === 'sm' ? 'h-4 w-4' : 'h-6 w-6'
  return (
    <div className="inline-flex items-center gap-0.5" role={readOnly ? 'img' : 'radiogroup'} aria-label={`${label}: ${value || 0} of 5`}>
      {[1, 2, 3, 4, 5].map((n) => {
        const filled = n <= value
        const star = <Star className={`${sz} ${filled ? 'fill-amber-400 text-amber-400' : 'text-slate-400/60'}`} />
        return readOnly ? (
          <span key={n}>{star}</span>
        ) : (
          <button
            key={n}
            type="button"
            role="radio"
            aria-checked={value === n}
            aria-label={`${n} star${n > 1 ? 's' : ''}`}
            onClick={() => onChange?.(n)}
            className="rounded p-0.5 transition hover:scale-110"
          >
            {star}
          </button>
        )
      })}
    </div>
  )
}
