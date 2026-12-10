import { Link } from 'react-router-dom'
import { MotionConfig, motion, useReducedMotion } from 'framer-motion'
import {
  ArrowRight, BarChart3, Bell, CalendarClock, FileText, KanbanSquare, Lock, ShieldCheck, Users,
} from 'lucide-react'
import Logo from '../../components/layout/Logo'
import ThemeToggle from '../../components/layout/ThemeToggle'
import { useAuth } from '../../context/AuthContext'

const STAGES = [
  { name: 'Applied', color: '#64748b', cards: ['Candidate A', 'Candidate B', 'Candidate C'] },
  { name: 'Screening', color: '#3b82f6', cards: ['Candidate D', 'Candidate E'] },
  { name: 'Interview', color: '#f59e0b', cards: ['Candidate F'] },
  { name: 'Hired', color: '#22c55e', cards: ['Candidate G'] },
]

/** Calm, visually stable preview of the Kanban board with reduced-motion support. */
function BoardPreview() {
  const prefersReducedMotion = useReducedMotion()

  return (
    <motion.div
      className="glass relative rounded-3xl p-4 shadow-2xl"
      aria-hidden="true"
      initial={prefersReducedMotion ? false : { opacity: 0, y: 10 }}
      animate={{ opacity: 1, y: 0 }}
      transition={prefersReducedMotion ? { duration: 0 } : { duration: 0.45, ease: 'easeOut' }}
    >
      <div className="mb-3 flex items-center gap-1.5">
        <span className="h-2.5 w-2.5 rounded-full bg-red-400/80" /><span className="h-2.5 w-2.5 rounded-full bg-amber-400/80" /><span className="h-2.5 w-2.5 rounded-full bg-emerald-400/80" />
        <span className="ml-3 text-[11px] text-slate-400">Pipeline · sample layout</span>
      </div>
      <div className="grid grid-cols-4 gap-2.5">
        {STAGES.map((s) => (
          <div key={s.name} className="rounded-xl bg-white/5 p-2">
            <div className="mb-2 flex items-center gap-1.5 text-[11px] font-semibold text-slate-200">
              <span className="h-2 w-2 rounded-full" style={{ background: s.color }} />{s.name}
              <span className="ml-auto text-slate-400">{s.cards.length}</span>
            </div>
            <div className="space-y-2">
              {s.cards.map((c) => (
                <div
                  key={c}
                  className="rounded-lg border border-white/10 bg-ink-800/80 p-2 transition-colors duration-200 hover:border-white/20"
                >
                  <div className="h-1.5 w-10 rounded bg-white/30" />
                  <div className="mt-1.5 h-1.5 w-14 rounded bg-white/10" />
                  <div className="mt-2 flex gap-1"><span className="h-3 w-3 rounded-full bg-gradient-to-br from-royal-500 to-volt-500" /><span className="h-1.5 w-8 self-center rounded bg-white/10" /></div>
                </div>
              ))}
            </div>
          </div>
        ))}
      </div>
    </motion.div>
  )
}

const FEATURES = [
  { icon: KanbanSquare, title: 'A pipeline you can drag', text: 'Move candidates between seven stages. Every move is saved, timestamped and attributed, so you can see how long each person waited in each stage.', wide: true },
  { icon: CalendarClock, title: 'Interviews without double-booking', text: 'HireFlow blocks overlapping slots for the same interviewer and lets you reschedule or cancel with a reason.' },
  { icon: FileText, title: 'Resumes kept private', text: 'PDF uploads are checked by content, stored outside the public web root and only served to people allowed to see the candidate.' },
  { icon: BarChart3, title: 'Analytics from your own records', text: 'Funnel, time to hire, job performance and interview outcomes are calculated from the database, never sampled or estimated.', wide: true },
  { icon: Bell, title: 'Notifications that matter', text: 'New applications, interview assignments, reschedules, feedback and stage changes arrive in-app.' },
  { icon: Users, title: 'Three roles, enforced on the server', text: 'Admins, recruiters and interviewers each see only what their work needs.' },
]

const FLOW = [
  ['Open a role', 'Draft the job, set skills and salary range, then publish when it is ready.'],
  ['Collect candidates', 'Add candidates, attach a PDF resume and link them to the job they applied for.'],
  ['Move them forward', 'Screen, shortlist and interview using the board. Leave notes along the way.'],
  ['Interview and decide', 'Interviewers submit ratings and a recommendation. You select, reject or hire.'],
  ['Learn from the numbers', 'See where candidates drop off and how long hiring really takes.'],
]

const STATS = [
  ['7', 'pipeline stages with full history'],
  ['3', 'roles with server-side access rules'],
  ['12', 'tables in a migration-managed PostgreSQL schema'],
  ['0', 'hardcoded chart values'],
]

export default function Landing() {
  const { isAuthenticated } = useAuth()
  const cta = isAuthenticated ? { to: '/app/dashboard', label: 'Open workspace' } : { to: '/register', label: 'Create an account' }

  return (
    <MotionConfig reducedMotion="user">
      <div className="bg-ink-950 text-slate-100">
      <header className="sticky top-0 z-30 border-b border-white/5 bg-ink-950/80 backdrop-blur-xl">
        <div className="mx-auto flex h-16 max-w-6xl items-center justify-between px-5">
          <Logo />
          <nav className="hidden items-center gap-7 text-sm text-slate-300 md:flex">
            <a href="#features" className="hover:text-white">Features</a>
            <a href="#workflow" className="hover:text-white">How it works</a>
            <a href="#facts" className="hover:text-white">Facts</a>
          </nav>
          <div className="flex items-center gap-2">
            <ThemeToggle className="!hidden sm:!inline-flex text-slate-300" />
            {!isAuthenticated && <Link to="/login" className="btn-ghost text-slate-200">Log in</Link>}
            <Link to={cta.to} className="btn-primary">{isAuthenticated ? 'Open workspace' : 'Get started'}</Link>
          </div>
        </div>
      </header>

      <section className="relative overflow-hidden">
        <div className="absolute -left-40 -top-24 h-[28rem] w-[28rem] rounded-full bg-royal-600/40 blur-[130px]" />
        <div className="absolute -right-32 top-32 h-[26rem] w-[26rem] rounded-full bg-volt-500/30 blur-[130px]" />
        <div className="relative mx-auto grid max-w-6xl items-center gap-12 px-5 pb-24 pt-20 lg:grid-cols-[1fr_1.05fr] lg:pt-28">
          <div>
            <h1 className="text-5xl font-extrabold leading-[1.02] sm:text-6xl">
              Hiring that moves as fast as your team does.
            </h1>
            <p className="mt-6 max-w-lg text-lg text-slate-300">
              HireFlow keeps jobs, candidates, resumes, interviews and decisions in one place, so nobody has to ask where a candidate stands.
            </p>
            <div className="mt-8 flex flex-wrap gap-3">
              <Link to={cta.to} className="btn-primary !px-5 !py-3 !text-base">{cta.label}<ArrowRight className="h-4 w-4" /></Link>
              {!isAuthenticated && <Link to="/login" className="btn !border !border-white/15 !px-5 !py-3 !text-base text-slate-100 hover:bg-white/5">Log in</Link>}
            </div>
          </div>
          <div><BoardPreview /></div>
        </div>
      </section>

      <section className="mx-auto max-w-6xl px-5 py-20">
        <h2 className="max-w-2xl text-3xl font-extrabold sm:text-4xl">A single record for every application, from first click to offer.</h2>
        <p className="mt-4 max-w-2xl text-slate-300">
          Spreadsheets lose history and inboxes lose context. HireFlow stores each application with its stage changes, notes, interviews and feedback, so recruiters, interviewers and admins always work from the same facts.
        </p>
      </section>

      <section id="features" className="mx-auto max-w-6xl px-5 pb-20">
        <div className="grid gap-4 md:grid-cols-3">
          {FEATURES.map(({ icon: Icon, title, text, wide }) => (
            <div key={title} className={`rounded-2xl border border-white/10 bg-gradient-to-br from-white/[0.06] to-white/[0.02] p-6 ${wide ? 'md:col-span-2' : ''}`}>
              <span className="grid h-10 w-10 place-items-center rounded-xl bg-gradient-to-br from-royal-500 to-volt-500"><Icon className="h-5 w-5 text-white" /></span>
              <h3 className="mt-4 text-xl font-bold">{title}</h3>
              <p className="mt-2 max-w-xl text-sm leading-relaxed text-slate-300">{text}</p>
            </div>
          ))}
        </div>
      </section>

      <section id="workflow" className="border-y border-white/5 bg-ink-900/60">
        <div className="mx-auto max-w-6xl px-5 py-20">
          <h2 className="text-3xl font-extrabold sm:text-4xl">How a hire moves through HireFlow</h2>
          <ol className="mt-10 grid gap-5 md:grid-cols-5">
            {FLOW.map(([t, d], i) => (
              <li key={t} className="relative">
                <span className="font-display text-4xl font-extrabold text-royal-400/70">{i + 1}</span>
                <h3 className="mt-2 text-base font-bold">{t}</h3>
                <p className="mt-1.5 text-sm text-slate-400">{d}</p>
              </li>
            ))}
          </ol>
        </div>
      </section>

      <section id="facts" className="mx-auto max-w-6xl px-5 py-20">
        <dl className="grid gap-8 sm:grid-cols-2 lg:grid-cols-4">
          {STATS.map(([n, l]) => (
            <div key={l} className="border-l-2 border-royal-500/60 pl-5">
              <dt className="font-display bg-gradient-to-r from-royal-300 to-volt-400 bg-clip-text text-5xl font-extrabold text-transparent">{n}</dt>
              <dd className="mt-1 text-sm text-slate-300">{l}</dd>
            </div>
          ))}
        </dl>
        <div className="mt-12 flex flex-wrap gap-6 text-sm text-slate-400">
          <span className="inline-flex items-center gap-2"><ShieldCheck className="h-4 w-4 text-emerald-400" />BCrypt passwords and signed JWT sessions</span>
          <span className="inline-flex items-center gap-2"><Lock className="h-4 w-4 text-emerald-400" />Resume access checked on every download</span>
        </div>
      </section>

      <section className="mx-auto max-w-6xl px-5 pb-24">
        <div className="relative overflow-hidden rounded-3xl bg-gradient-to-br from-royal-600 to-volt-600 p-10 text-center sm:p-14">
          <h2 className="mx-auto max-w-2xl text-3xl font-extrabold text-white sm:text-4xl">Give every candidate a clear next step.</h2>
          <p className="mx-auto mt-3 max-w-xl text-white/80">Set up your first job in a few minutes and bring your hiring team into one workspace.</p>
          <Link to={cta.to} className="btn mt-7 bg-white !px-6 !py-3 !text-base text-royal-700 hover:bg-slate-100">{cta.label}</Link>
        </div>
      </section>

      <footer className="border-t border-white/5">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-4 px-5 py-8 text-sm text-slate-400">
          <Logo />
          <p>HireFlow · Recruitment and applicant tracking · Java, Spring Boot, React and PostgreSQL</p>
        </div>
      </footer>
      </div>
    </MotionConfig>
  )
}
