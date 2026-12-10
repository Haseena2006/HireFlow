import { Link } from 'react-router-dom'
import Logo from '../../components/layout/Logo'
import ThemeToggle from '../../components/layout/ThemeToggle'

export default function AuthShell({ title, subtitle, children, footer }) {
  return (
    <div className="grid min-h-screen lg:grid-cols-[1.05fr_1fr]">
      <aside className="relative hidden overflow-hidden bg-ink-950 p-12 text-white lg:flex lg:flex-col lg:justify-between">
        <div className="absolute -left-24 top-1/4 h-96 w-96 rounded-full bg-royal-600/40 blur-[110px]" />
        <div className="absolute -right-10 bottom-0 h-80 w-80 rounded-full bg-volt-500/30 blur-[100px]" />
        <Link to="/" className="relative"><Logo /></Link>
        <div className="relative max-w-md">
          <h2 className="text-4xl font-extrabold leading-tight">Every candidate, every stage, one clear view.</h2>
          <p className="mt-4 text-slate-300">Move applicants through your pipeline, schedule interviews without clashes and read hiring numbers straight from your own data.</p>
        </div>
        <p className="relative text-xs text-slate-400">HireFlow · Recruitment and applicant tracking</p>
      </aside>
      <main className="relative flex items-center justify-center px-5 py-10">
        <div className="absolute right-4 top-4"><ThemeToggle /></div>
        <div className="w-full max-w-md">
          <Link to="/" className="mb-8 inline-block lg:hidden"><Logo /></Link>
          <h1 className="text-3xl font-extrabold">{title}</h1>
          <p className="text-muted mt-1 text-sm">{subtitle}</p>
          <div className="mt-6">{children}</div>
          {footer && <div className="text-muted mt-6 text-center text-sm">{footer}</div>}
        </div>
      </main>
    </div>
  )
}
