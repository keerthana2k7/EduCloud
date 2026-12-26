import React from 'react';
import { Link } from 'react-router-dom';
import { ShieldCheck, BarChart3, LockKeyhole, Layers } from 'lucide-react';
import { BrandLogo } from '../components/ui/BrandLogo';
import { ThemeToggle } from '../components/ui/ThemeToggle';

const HIGHLIGHTS = [
  {
    icon: ShieldCheck,
    title: 'Zero-Trust Auth Architecture',
    desc: 'In-memory JWT access tokens paired with HttpOnly rotating refresh cookies and double-submit CSRF.',
  },
  {
    icon: LockKeyhole,
    title: 'Strict RBAC & IDOR Defense',
    desc: 'Every API route enforces role checks and resource ownership across Admin, Faculty, and Student views.',
  },
  {
    icon: BarChart3,
    title: 'Live Academic Analytics',
    desc: 'Real-time attendance warnings, weighted CBCS GPA/CGPA computation, and formula-safe exports.',
  },
  {
    icon: Layers,
    title: 'Immutable Audit Trail',
    desc: 'Authentication events, token rotations, and academic changes are logged for compliance.',
  },
];

export function AuthLayout({ children }) {
  return (
    <div className="grid min-h-screen grid-cols-1 bg-surface-light dark:bg-surface-dark lg:grid-cols-12">
      {/* Left Brand Showcase */}
      <aside className="relative hidden overflow-hidden bg-gradient-to-br from-navy-950 via-navy-900 to-brand-950 p-10 text-white lg:col-span-6 lg:flex lg:flex-col lg:justify-between xl:col-span-5">
        <div className="ec-grid-bg pointer-events-none absolute inset-0 opacity-40" />
        <div className="pointer-events-none absolute -right-24 -top-24 h-80 w-80 rounded-full bg-brand-500/25 blur-3xl" />
        <div className="pointer-events-none absolute -bottom-24 -left-16 h-72 w-72 rounded-full bg-sky-500/15 blur-3xl" />

        <div className="relative z-10 flex items-center justify-between">
          <Link to="/" className="focus:outline-none">
            <BrandLogo inverted />
          </Link>
        </div>

        <div className="relative z-10 my-12 space-y-8">
          <div className="space-y-4">
            <span className="inline-flex items-center rounded-full bg-white/10 px-3 py-1 text-[11px] font-semibold uppercase tracking-wider text-brand-200 ring-1 ring-inset ring-white/15">
              Cloud Student Management
            </span>
            <h1 className="text-3xl font-bold leading-tight tracking-tight xl:text-4xl">
              Academic operations, secured and unified.
            </h1>
            <p className="max-w-md text-sm leading-relaxed text-slate-300">
              Manage enrollments, attendance, examinations, CBCS grading, and institutional insights from one role-aware workspace.
            </p>
          </div>

          <div className="grid gap-4">
            {HIGHLIGHTS.map((item) => {
              const Icon = item.icon;
              return (
                <div
                  key={item.title}
                  className="flex items-start gap-3.5 rounded-2xl bg-white/5 p-3.5 ring-1 ring-inset ring-white/10 backdrop-blur-sm"
                >
                  <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-brand-500/20 text-brand-200">
                    <Icon className="h-4 w-4" />
                  </div>
                  <div>
                    <h2 className="text-xs font-semibold text-white">{item.title}</h2>
                    <p className="mt-0.5 text-xs leading-relaxed text-slate-300/85">{item.desc}</p>
                  </div>
                </div>
              );
            })}
          </div>
        </div>

        <div className="relative z-10 flex items-center justify-between text-xs text-slate-400">
          <span>EduCloud Academic Platform</span>
          <span>Spring Boot 3.5 · React · MySQL 8</span>
        </div>
      </aside>

      {/* Right Auth Content */}
      <main className="relative flex flex-col justify-between p-6 sm:p-10 lg:col-span-6 xl:col-span-7">
        <div className="flex items-center justify-between">
          <div className="lg:hidden">
            <Link to="/">
              <BrandLogo />
            </Link>
          </div>
          <div className="ml-auto flex items-center gap-3">
            <Link
              to="/"
              className="text-xs font-medium text-slate-600 transition hover:text-navy-900 dark:text-slate-400 dark:hover:text-white"
            >
              Back to Home
            </Link>
            <ThemeToggle />
          </div>
        </div>

        <div className="mx-auto my-10 w-full max-w-md animate-fade-in">{children}</div>

        <p className="text-center text-xs text-slate-500 dark:text-slate-400">
          Protected by role-based access control, BCrypt hashing, and rotating refresh tokens.
        </p>
      </main>
    </div>
  );
}
