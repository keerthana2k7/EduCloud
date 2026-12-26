import React from 'react';
import { Link } from 'react-router-dom';
import { Compass, ArrowLeft, Home } from 'lucide-react';
import { BrandLogo } from '../../components/ui/BrandLogo';
import { ThemeToggle } from '../../components/ui/ThemeToggle';
import { Button } from '../../components/ui/Button';
import { useAuth } from '../../context/AuthContext';

export function NotFoundPage() {
  const { isAuthenticated, dashboardPath } = useAuth();

  return (
    <div className="flex min-h-screen flex-col bg-surface-light dark:bg-surface-dark">
      <header className="flex items-center justify-between px-6 py-4">
        <Link to="/">
          <BrandLogo />
        </Link>
        <ThemeToggle />
      </header>

      <main className="flex flex-1 flex-col items-center justify-center px-6 py-12 text-center">
        <div className="mb-5 flex h-16 w-16 items-center justify-center rounded-2xl bg-brand-100 text-brand-600 shadow-sm dark:bg-brand-500/15 dark:text-brand-300">
          <Compass className="h-8 w-8" />
        </div>
        <p className="font-mono text-xs font-semibold uppercase tracking-widest text-brand-600 dark:text-brand-400">
          Error 404
        </p>
        <h1 className="mt-2 text-3xl font-bold tracking-tight text-navy-900 dark:text-white">
          Page Not Found
        </h1>
        <p className="mt-2.5 max-w-md text-sm leading-relaxed text-slate-600 dark:text-slate-400">
          The page you are looking for does not exist or may have been moved. Use the links below to get back on track.
        </p>
        <div className="mt-7 flex flex-wrap items-center justify-center gap-3">
          {isAuthenticated ? (
            <Link to={dashboardPath}>
              <Button>
                <ArrowLeft className="h-4 w-4" />
                Back to Dashboard
              </Button>
            </Link>
          ) : (
            <Link to="/login">
              <Button>Go to Sign In</Button>
            </Link>
          )}
          <Link to="/">
            <Button variant="secondary">
              <Home className="h-4 w-4" />
              Home
            </Button>
          </Link>
        </div>
      </main>
    </div>
  );
}
