export default function Tabs({ tabs, active, onChange }) {
  return (
    <div className="scroll-thin flex gap-1 overflow-x-auto border-b hairline" role="tablist">
      {tabs.map((t) => (
        <button
          key={t.id}
          role="tab"
          aria-selected={active === t.id}
          onClick={() => onChange(t.id)}
          className={`relative whitespace-nowrap px-4 py-2.5 text-sm font-semibold transition ${active === t.id ? 'text-royal-500 dark:text-royal-300' : 'text-muted hover:opacity-80'}`}
        >
          {t.label}{t.count != null && <span className="ml-1.5 rounded-full bg-royal-500/15 px-1.5 py-0.5 text-[11px]">{t.count}</span>}
          {active === t.id && <span className="absolute inset-x-2 -bottom-px h-0.5 rounded bg-gradient-to-r from-royal-500 to-volt-500" />}
        </button>
      ))}
    </div>
  )
}
