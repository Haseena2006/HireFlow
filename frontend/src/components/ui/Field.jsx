import { forwardRef } from 'react'

export function Field({ label, error, hint, children, className = '', htmlFor }) {
  return (
    <div className={className}>
      {label && <label className="label" htmlFor={htmlFor}>{label}</label>}
      {children}
      {hint && !error && <p className="text-muted mt-1 text-xs">{hint}</p>}
      {error && <p className="field-error" role="alert">{error}</p>}
    </div>
  )
}

export const Input = forwardRef(function Input({ error, ...props }, ref) {
  return <input ref={ref} className="input" aria-invalid={error ? 'true' : undefined} {...props} />
})

export const Select = forwardRef(function Select({ error, children, ...props }, ref) {
  return <select ref={ref} className="input" aria-invalid={error ? 'true' : undefined} {...props}>{children}</select>
})

export const Textarea = forwardRef(function Textarea({ error, rows = 4, ...props }, ref) {
  return <textarea ref={ref} rows={rows} className="input resize-y" aria-invalid={error ? 'true' : undefined} {...props} />
})
