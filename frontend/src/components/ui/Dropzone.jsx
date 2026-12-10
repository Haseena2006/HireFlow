import { useRef, useState } from 'react'
import { UploadCloud } from 'lucide-react'

export const MAX_RESUME_BYTES = 5 * 1024 * 1024

/** Client-side check only – the backend re-validates the real file content. */
export function validateResumeFile(file) {
  if (!file) return 'Choose a file.'
  const isPdf = file.type === 'application/pdf' || file.name.toLowerCase().endsWith('.pdf')
  if (!isPdf) return 'Only PDF files are accepted.'
  if (file.size > MAX_RESUME_BYTES) return 'The file is larger than 5 MB.'
  if (file.size === 0) return 'The file is empty.'
  return null
}

export default function Dropzone({ onFile, busy, progress }) {
  const inputRef = useRef(null)
  const [over, setOver] = useState(false)
  const [error, setError] = useState(null)

  const handle = (file) => {
    const err = validateResumeFile(file)
    setError(err)
    if (!err) onFile(file)
  }
  return (
    <div>
      <div
        onDragOver={(e) => { e.preventDefault(); setOver(true) }}
        onDragLeave={() => setOver(false)}
        onDrop={(e) => { e.preventDefault(); setOver(false); handle(e.dataTransfer.files?.[0]) }}
        className={`flex cursor-pointer flex-col items-center justify-center rounded-2xl border-2 border-dashed px-4 py-8 text-center transition ${over ? 'border-royal-500 bg-royal-500/10' : 'hairline hover:border-royal-400'}`}
        onClick={() => !busy && inputRef.current?.click()}
        role="button"
        tabIndex={0}
        onKeyDown={(e) => (e.key === 'Enter' || e.key === ' ') && inputRef.current?.click()}
      >
        <UploadCloud className="mb-2 h-8 w-8 text-royal-400" />
        <p className="text-sm font-semibold">{busy ? `Uploading… ${progress ?? 0}%` : 'Drop a PDF resume here or click to browse'}</p>
        <p className="text-muted mt-1 text-xs">PDF only, up to 5 MB</p>
        <input ref={inputRef} type="file" accept="application/pdf,.pdf" hidden data-testid="resume-input" onChange={(e) => { handle(e.target.files?.[0]); e.target.value = '' }} />
      </div>
      {error && <p className="field-error" role="alert">{error}</p>}
    </div>
  )
}
