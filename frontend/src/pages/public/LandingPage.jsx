import React from 'react';
import { Link } from 'react-router-dom';
import {
  ArrowRight,
  ShieldCheck,
  GraduationCap,
  Users,
  Settings2,
  CalendarCheck2,
  Award,
  FileSpreadsheet,
  Lock,
  Layers,
  CheckCircle2,
} from 'lucide-react';
import { BrandLogo } from '../../components/ui/BrandLogo';
import { ThemeToggle } from '../../components/ui/ThemeToggle';
import { Button } from '../../components/ui/Button';
import { Badge } from '../../components/ui/Badge';
import { useAuth } from '../../context/AuthContext';

const FEATURES = [
  {
    icon: ShieldCheck,
    title: 'Enterprise-Grade Security',
    description:
      'Stateless JWT access tokens kept in memory, SHA-256 hashed rotating refresh cookies, reuse detection, CSRF double-submit, and login rate limiting.',
    tone: 'bg-brand-50 text-brand-600 dark:bg-brand-500/15 dark:text-brand-300',
  },
  {
    icon: CalendarCheck2,
    title: 'Attendance Intelligence',
    description:
      'Single and bulk session marking with duplicate protection, accurate percentage tracking, and automated low-attendance (< 75%) warnings.',
    tone: 'bg-emerald-50 text-emerald-600 dark:bg-emerald-500/15 dark:text-emerald-300',
  },
  {
    icon: Award,
    title: 'CBCS Grading & Transcripts',
    description:
      'Server-side 10-point CBCS grading using precise BigDecimal math, weighted SGPA/CGPA calculations, and exam bounds validation.',
    tone: 'bg-amber-50 text-amber-600 dark:bg-amber-500/15 dark:text-amber-300',
  },
  {
    icon: FileSpreadsheet,
    title: 'Audit Logs & Safe Exports',
    description:
      'Immutable security and administrative event logs paired with RFC-4180 CSV reports protected against spreadsheet formula injection.',
    tone: 'bg-navy-50 text-navy-700 dark:bg-slate-800 dark:text-slate-200',
  },
];

const ROLE_CARDS = [
  {
    role: 'Administrator',
    icon: Settings2,
    accent: 'from-navy-900 to-brand-700',
    points: [
      'Institution-wide KPI dashboard & department distribution',
      'Full lifecycle management for students, faculty & courses',
      'CSV exports, announcements & audit log monitoring',
    ],
  },
  {
    role: 'Faculty',
    icon: Users,
    accent: 'from-brand-700 to-brand-500',
    points: [
      'Overview of assigned courses & enrolled student counts',
      'Bulk attendance marking & low-attendance alerts',
      'Marks entry & scoped course announcements',
    ],
  },
  {
    role: 'Student',
    icon: GraduationCap,
    accent: 'from-sky-600 to-brand-600',
    points: [
      'Personal CGPA, attendance rate & warning indicators',
      'Course-by-course attendance breakdown & results',
      'Scoped announcements & printable academic standing',
    ],
  },
];

export function LandingPage() {
  const { isAuthenticated, dashboardPath } = useAuth();

  return (
    <div className="min-h-screen bg-surface-light dark:bg-surface-dark">
      {/* Top Navbar */}
      <header className="sticky top-0 z-30 border-b border-slate-200/70 bg-white/80 backdrop-blur-md dark:border-slate-800/80 dark:bg-surface-dark/80">
        <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6 lg:px-8">
          <Link to="/" className="focus:outline-none">
            <BrandLogo />
          </Link>
          <nav className="hidden items-center gap-6 text-sm font-medium text-slate-600 dark:text-slate-300 md:flex">
            <a href="#features" className="transition hover:text-brand-600 dark:hover:text-brand-400">
              Capabilities
            </a>
            <a href="#roles" className="transition hover:text-brand-600 dark:hover:text-brand-400">
              Portals
            </a>
            <a href="#security" className="transition hover:text-brand-600 dark:hover:text-brand-400">
              Security
            </a>
          </nav>
          <div className="flex items-center gap-2.5">
            <ThemeToggle />
            <Link to={isAuthenticated ? dashboardPath : '/login'}>
              <Button size="sm" className="gap-1.5">
                {isAuthenticated ? 'Open Dashboard' : 'Sign In'}
                <ArrowRight className="h-3.5 w-3.5" />
              </Button>
            </Link>
          </div>
        </div>
      </header>

      {/* Hero Section */}
      <section className="relative overflow-hidden border-b border-slate-200/70 dark:border-slate-800/70">
        <div className="ec-grid-bg pointer-events-none absolute inset-0 opacity-60 dark:opacity-35" />
        <div className="pointer-events-none absolute left-1/2 top-0 h-[420px] w-[760px] -translate-x-1/2 rounded-full bg-brand-500/15 blur-3xl dark:bg-brand-500/20" />

        <div className="relative mx-auto grid max-w-7xl items-center gap-12 px-4 py-20 sm:px-6 lg:grid-cols-12 lg:px-8 lg:py-24">
          <div className="space-y-7 lg:col-span-7">
            <Badge tone="brand" className="px-3 py-1 text-xs">
              <Layers className="h-3.5 w-3.5" />
              Module 7 · Full-Stack React + Spring Boot 3.5
            </Badge>

            <h1 className="text-4xl font-extrabold tracking-tight text-navy-900 dark:text-white sm:text-5xl lg:text-6xl">
              The modern cloud OS for{' '}
              <span className="bg-gradient-to-r from-brand-600 to-sky-500 bg-clip-text text-transparent dark:from-brand-400 dark:to-sky-400">
                student management
              </span>
              .
            </h1>

            <p className="max-w-2xl text-base leading-relaxed text-slate-600 dark:text-slate-300 sm:text-lg">
              EduCloud replaces fragmented spreadsheets with a unified, role-based platform for administrators, faculty, and students — backed by JWT refresh-token rotation, Flyway-managed MySQL 8, and real-time analytics.
            </p>

            <div className="flex flex-wrap items-center gap-3.5 pt-1">
              <Link to={isAuthenticated ? dashboardPath : '/login'}>
                <Button size="lg" className="shadow-glow">
                  {isAuthenticated ? 'Go to Dashboard' : 'Access Portal'}
                  <ArrowRight className="h-4 w-4" />
                </Button>
              </Link>
              <a href="#roles">
                <Button variant="secondary" size="lg">
                  Explore Role Portals
                </Button>
              </a>
            </div>

            <div className="flex flex-wrap items-center gap-x-6 gap-y-2 pt-2 text-xs font-medium text-slate-500 dark:text-slate-400">
              <span className="inline-flex items-center gap-1.5">
                <CheckCircle2 className="h-4 w-4 text-emerald-500" />
                16 Normalized Tables
              </span>
              <span className="inline-flex items-center gap-1.5">
                <CheckCircle2 className="h-4 w-4 text-emerald-500" />
                14 REST Controllers
              </span>
              <span className="inline-flex items-center gap-1.5">
                <CheckCircle2 className="h-4 w-4 text-emerald-500" />
                29/29 Backend Tests Passing
              </span>
            </div>
          </div>

          {/* Preview Dashboard Card */}
          <div className="lg:col-span-5">
            <div className="relative rounded-3xl border border-slate-200/80 bg-white/90 p-5 shadow-elevated backdrop-blur dark:border-slate-800 dark:bg-surface-darkCard/95">
              <div className="mb-4 flex items-center justify-between border-b border-slate-100 pb-3.5 dark:border-slate-800">
                <div className="flex items-center gap-2">
                  <span className="h-2.5 w-2.5 rounded-full bg-rose-400" />
                  <span className="h-2.5 w-2.5 rounded-full bg-amber-400" />
                  <span className="h-2.5 w-2.5 rounded-full bg-emerald-400" />
                </div>
                <span className="font-mono text-[11px] text-slate-400">educloud.local / dashboard</span>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div className="rounded-2xl bg-navy-900 p-4 text-white dark:bg-navy-950">
                  <p className="text-[11px] text-slate-300">Active Modules</p>
                  <p className="mt-1 text-2xl font-bold">14 APIs</p>
                  <p className="mt-1 text-[11px] text-brand-300">RBAC protected</p>
                </div>
                <div className="rounded-2xl border border-slate-200/80 bg-slate-50 p-4 dark:border-slate-800 dark:bg-slate-900/60">
                  <p className="text-[11px] text-slate-500 dark:text-slate-400">Auth Strategy</p>
                  <p className="mt-1 text-2xl font-bold text-navy-900 dark:text-white">Dual</p>
                  <p className="mt-1 text-[11px] text-emerald-600 dark:text-emerald-400">JWT + HttpOnly</p>
                </div>
              </div>

              <div className="mt-4 space-y-2.5 rounded-2xl border border-slate-200/80 bg-slate-50/70 p-4 dark:border-slate-800 dark:bg-slate-900/40">
                <div className="flex items-center justify-between text-xs font-medium text-navy-900 dark:text-slate-200">
                  <span>Attendance Threshold Monitor</span>
                  <span className="font-mono text-brand-600 dark:text-brand-400">75% rule</span>
                </div>
                {[
                  { label: 'Computer Science', pct: 88, color: 'bg-brand-600' },
                  { label: 'Electronics', pct: 82, color: 'bg-sky-500' },
                  { label: 'Data Science', pct: 91, color: 'bg-emerald-500' },
                ].map((bar) => (
                  <div key={bar.label} className="space-y-1">
                    <div className="flex justify-between text-[11px] text-slate-500 dark:text-slate-400">
                      <span>{bar.label}</span>
                      <span>{bar.pct}%</span>
                    </div>
                    <div className="h-2 overflow-hidden rounded-full bg-slate-200 dark:bg-slate-800">
                      <div
                        className={`h-full rounded-full ${bar.color}`}
                        style={{ width: `${bar.pct}%` }}
                      />
                    </div>
                  </div>
                ))}
              </div>
              <p className="mt-3 text-center text-[10px] text-slate-400">
                Illustrative interface preview · Live metrics load after sign-in
              </p>
            </div>
          </div>
        </div>
      </section>

      {/* Capabilities */}
      <section id="features" className="mx-auto max-w-7xl px-4 py-20 sm:px-6 lg:px-8">
        <div className="mx-auto max-w-2xl text-center">
          <Badge tone="navy">Platform Capabilities</Badge>
          <h2 className="mt-3 text-3xl font-bold tracking-tight text-navy-900 dark:text-white">
            Engineered for clarity, accuracy, and security
          </h2>
          <p className="mt-3 text-sm leading-relaxed text-slate-600 dark:text-slate-400">
            Every workflow connects directly to verified Spring Boot REST endpoints with strict validation and clear feedback states.
          </p>
        </div>

        <div className="mt-12 grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-4">
          {FEATURES.map((feature) => {
            const Icon = feature.icon;
            return (
              <div
                key={feature.title}
                className="ec-card p-6 transition duration-200 hover:-translate-y-1 hover:shadow-elevated"
              >
                <div className={`inline-flex h-11 w-11 items-center justify-center rounded-xl ${feature.tone}`}>
                  <Icon className="h-5 w-5" />
                </div>
                <h3 className="mt-4 text-sm font-semibold text-navy-900 dark:text-white">
                  {feature.title}
                </h3>
                <p className="mt-2 text-xs leading-relaxed text-slate-600 dark:text-slate-400">
                  {feature.description}
                </p>
              </div>
            );
          })}
        </div>
      </section>

      {/* Role Portals */}
      <section
        id="roles"
        className="border-y border-slate-200/70 bg-white py-20 dark:border-slate-800/80 dark:bg-navy-950/50"
      >
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="mx-auto max-w-2xl text-center">
            <Badge tone="brand">Role-Based Workspaces</Badge>
            <h2 className="mt-3 text-3xl font-bold tracking-tight text-navy-900 dark:text-white">
              Dedicated dashboards for every role
            </h2>
          </div>

          <div className="mt-12 grid grid-cols-1 gap-6 lg:grid-cols-3">
            {ROLE_CARDS.map((card) => {
              const Icon = card.icon;
              return (
                <div
                  key={card.role}
                  className="overflow-hidden rounded-2xl border border-slate-200/80 bg-white shadow-card dark:border-slate-800 dark:bg-surface-darkCard"
                >
                  <div className={`bg-gradient-to-r ${card.accent} px-6 py-5 text-white`}>
                    <div className="flex items-center gap-3">
                      <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-white/15 backdrop-blur-sm">
                        <Icon className="h-5 w-5" />
                      </div>
                      <h3 className="text-base font-semibold">{card.role} Portal</h3>
                    </div>
                  </div>
                  <ul className="space-y-3 p-6">
                    {card.points.map((point) => (
                      <li
                        key={point}
                        className="flex items-start gap-2.5 text-xs leading-relaxed text-slate-600 dark:text-slate-300"
                      >
                        <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-500" />
                        <span>{point}</span>
                      </li>
                    ))}
                  </ul>
                </div>
              );
            })}
          </div>
        </div>
      </section>

      {/* Security Banner */}
      <section id="security" className="mx-auto max-w-7xl px-4 py-20 sm:px-6 lg:px-8">
        <div className="relative overflow-hidden rounded-3xl bg-gradient-to-br from-navy-950 via-navy-900 to-brand-900 p-8 text-white shadow-elevated sm:p-12">
          <div className="ec-grid-bg pointer-events-none absolute inset-0 opacity-30" />
          <div className="relative z-10 flex flex-col items-start justify-between gap-8 lg:flex-row lg:items-center">
            <div className="max-w-2xl space-y-3">
              <div className="inline-flex items-center gap-2 rounded-full bg-white/10 px-3 py-1 text-xs font-medium text-brand-200">
                <Lock className="h-3.5 w-3.5" />
                Security-First Design
              </div>
              <h2 className="text-2xl font-bold tracking-tight sm:text-3xl">
                Built without shortcuts — zero tokens in localStorage
              </h2>
              <p className="text-sm leading-relaxed text-slate-300">
                Access tokens live solely in memory. Page reloads restore sessions silently via an HttpOnly SameSite=Lax cookie guarded by double-submit CSRF tokens and single-flight rotation.
              </p>
            </div>
            <Link to={isAuthenticated ? dashboardPath : '/login'} className="shrink-0">
              <Button variant="secondary" size="lg" className="border-white/20 bg-white text-navy-900 hover:bg-slate-100 dark:bg-white dark:text-navy-900">
                {isAuthenticated ? 'Open Workspace' : 'Sign In Securely'}
                <ArrowRight className="h-4 w-4" />
              </Button>
            </Link>
          </div>
        </div>
      </section>

      {/* Footer */}
      <footer className="border-t border-slate-200/70 py-8 dark:border-slate-800/80">
        <div className="mx-auto flex max-w-7xl flex-col items-center justify-between gap-4 px-4 text-xs text-slate-500 dark:text-slate-400 sm:flex-row sm:px-6 lg:px-8">
          <BrandLogo />
          <p>EduCloud — Cloud-Based Student Management System · Module 6 Frontend Foundation</p>
        </div>
      </footer>
    </div>
  );
}
