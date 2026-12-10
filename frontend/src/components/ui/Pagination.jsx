import { ChevronLeft, ChevronRight } from 'lucide-react'

export default function Pagination({ page, totalPages, totalElements, size, onPage }) {
  if (!totalElements) return null
  const from = page * size + 1
  const to = Math.min((page + 1) * size, totalElements)
  return (
    <div className="flex flex-wrap items-center justify-between gap-3 px-1 pt-4 text-sm">
      <p className="text-muted">Showing {from}–{to} of {totalElements}</p>
      <div className="flex items-center gap-1">
        <button className="btn-secondary !px-2.5" disabled={page <= 0} onClick={() => onPage(page - 1)} aria-label="Previous page"><ChevronLeft className="h-4 w-4" /></button>
        <span className="px-3 font-semibold">{page + 1} / {Math.max(totalPages, 1)}</span>
        <button className="btn-secondary !px-2.5" disabled={page + 1 >= totalPages} onClick={() => onPage(page + 1)} aria-label="Next page"><ChevronRight className="h-4 w-4" /></button>
      </div>
    </div>
  )
}
