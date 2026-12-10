import { initials } from '../../lib/format'

const GRADS = [
  'from-royal-500 to-volt-500', 'from-fuchsia-500 to-royal-500', 'from-volt-500 to-teal-400',
  'from-amber-400 to-rose-500', 'from-emerald-400 to-volt-500',
]
export default function Avatar({ name, size = 'md' }) {
  const idx = [...(name || '?')].reduce((a, c) => a + c.charCodeAt(0), 0) % GRADS.length
  const sz = size === 'sm' ? 'h-7 w-7 text-[10px]' : size === 'lg' ? 'h-14 w-14 text-lg' : 'h-9 w-9 text-xs'
  return (
    <span className={`grid shrink-0 place-items-center rounded-full bg-gradient-to-br font-bold text-white ${GRADS[idx]} ${sz}`} aria-hidden="true">
      {initials(name)}
    </span>
  )
}
