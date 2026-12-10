export default function Logo({ className = '', showText = true }) {
  return (
    <span className={`inline-flex items-center gap-2.5 ${className}`}>
      <svg viewBox="0 0 32 32" className="h-8 w-8" aria-hidden="true">
        <defs>
          <linearGradient id="hf-g" x1="0" y1="0" x2="1" y2="1"><stop stopColor="#7a57ff" /><stop offset="1" stopColor="#2d7bff" /></linearGradient>
        </defs>
        <rect width="32" height="32" rx="9" fill="url(#hf-g)" />
        <path d="M9 9v14M23 9v14M9 16h14" stroke="#fff" strokeWidth="3" strokeLinecap="round" />
      </svg>
      {showText && <span className="font-display text-xl font-extrabold tracking-tight">HireFlow</span>}
    </span>
  )
}
