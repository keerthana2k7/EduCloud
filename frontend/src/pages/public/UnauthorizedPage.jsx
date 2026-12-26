import React from 'react';
import { Link } from 'react-router-dom';
import { ShieldOff, ArrowLeft, Home } from 'lucide-react';
import { BrandLogo } from '../../components/ui/BrandLogo';
import { ThemeToggle } from '../../components/ui/ThemeToggle';
import { Button } from '../../components/ui/Button';
import { useAuth } from '../../context/AuthContext';

export function UnauthorizedPage() {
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
        <div className="mb-5 flex h-16 w-16 items-center justify-center rounded-2xl bg-rose-100 text-rose-600 shadow-sm dark:bg-rose-500/15 dark:text-rose-300">
          <ShieldOff className="h-8 w-8" />
        </div>
        <p className="font-mono text-xs font-semibold uppercase tracking-widest text-rose-600 dark:text-rose-400">
          Error 403
        </p>
        <h1 className="mt-2 text-3xl font-bold tracking-tight text-navy-900 dark:text-white">
          Access Restricted
        </h1>
        <p className="mt-2.5 max-w-md text-sm leading-relaxed text-slate-600 dark:text-slate-400">
          Your account does not have the required role permissions to open this page. Contact an administrator if you believe this is a mistake.
        </p>
        <div className="mt-7 flex flex-wrap items-center justify-center gap-3">
          {isAuthenticated ? (
            <Link to={dashboardPath}>
              <Button>
                <ArrowLeft className="h-4 w-4" />
                Return to My Dashboard
              </Button>
            </Link>
          ) : (
            <Link to="/login">
              <Button>Sign In</Button>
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
