import { AlertCircle, Inbox } from 'lucide-react'

export function EmptyState({ icon: Icon = Inbox, title, message, action }) {
  return (
    <div className="flex flex-col items-center justify-center px-6 py-14 text-center">
      <div className="mb-4 grid h-12 w-12 place-items-center rounded-2xl bg-royal-500/10 text-royal-400"><Icon className="h-6 w-6" /></div>
      <h3 className="text-base font-bold">{title}</h3>
      {message && <p className="text-muted mt-1 max-w-sm text-sm">{message}</p>}
      {action && <div className="mt-4">{action}</div>}
    </div>
  )
}

export function ErrorState({ message, onRetry }) {
  return (
    <div className="flex flex-col items-center justify-center px-6 py-14 text-center" role="alert">
      <div className="mb-4 grid h-12 w-12 place-items-center rounded-2xl bg-red-500/10 text-red-500"><AlertCircle className="h-6 w-6" /></div>
      <h3 className="text-base font-bold">Could not load this data</h3>
      <p className="text-muted mt-1 max-w-sm text-sm">{message}</p>
      {onRetry && <button className="btn-secondary mt-4" onClick={onRetry}>Try again</button>}
    </div>
  )
}
