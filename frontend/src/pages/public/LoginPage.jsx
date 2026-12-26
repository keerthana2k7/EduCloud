import React, { useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { Mail, Lock, Eye, EyeOff, ArrowRight, ShieldAlert } from 'lucide-react';
import { AuthLayout } from '../../layouts/AuthLayout';
import { Button } from '../../components/ui/Button';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { extractApiError, getDashboardPathForRoles } from '../../utils/format';

export function LoginPage() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const { login } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const location = useLocation();

  async function handleSubmit(event) {
    event.preventDefault();
    setError('');

    const trimmedEmail = email.trim();
    if (!trimmedEmail || !password) {
      setError('Please enter both your email address and password.');
      return;
    }

    setSubmitting(true);
    try {
      const user = await login(trimmedEmail, password);
      toast.success(`Welcome back, ${user.fullName}.`, 'Signed In');
      const requestedPath = location.state?.from?.pathname;
      const fallbackPath = getDashboardPathForRoles(user.roles);
      const rolePrefix = `/${fallbackPath.split('/')[1]}`;
      const isAllowedRedirect = requestedPath && requestedPath.startsWith(rolePrefix);
      navigate(isAllowedRedirect ? requestedPath : fallbackPath, {
        replace: true,
      });
    } catch (err) {
      setError(extractApiError(err, 'Invalid email or password.'));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <AuthLayout>
      <div className="ec-card p-7 shadow-elevated sm:p-8">
        <div className="mb-6">
          <h2 className="text-2xl font-bold tracking-tight text-navy-900 dark:text-white">
            Sign in to EduCloud
          </h2>
          <p className="mt-1.5 text-sm text-slate-500 dark:text-slate-400">
            Enter your institutional credentials to access your role dashboard.
          </p>
        </div>

        {error && (
          <div
            role="alert"
            className="mb-5 flex items-start gap-2.5 rounded-xl border border-rose-200 bg-rose-50 px-3.5 py-3 text-xs leading-relaxed text-rose-700 dark:border-rose-500/30 dark:bg-rose-950/30 dark:text-rose-300"
          >
            <ShieldAlert className="mt-0.5 h-4 w-4 shrink-0" />
            <span>{error}</span>
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-4" noValidate>
          <div>
            <label
              htmlFor="login-email"
              className="mb-1.5 block text-xs font-semibold text-navy-900 dark:text-slate-200"
            >
              Email Address
            </label>
            <div className="relative">
              <Mail className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
              <input
                id="login-email"
                name="email"
                type="email"
                autoComplete="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="name@institution.edu"
                className="ec-input pl-10"
              />
            </div>
          </div>

          <div>
            <label
              htmlFor="login-password"
              className="mb-1.5 block text-xs font-semibold text-navy-900 dark:text-slate-200"
            >
              Password
            </label>
            <div className="relative">
              <Lock className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
              <input
                id="login-password"
                name="password"
                type={showPassword ? 'text' : 'password'}
                autoComplete="current-password"
                required
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="Enter your password"
                className="ec-input pl-10 pr-10"
              />
              <button
                type="button"
                onClick={() => setShowPassword((prev) => !prev)}
                aria-label={showPassword ? 'Hide password' : 'Show password'}
                className="absolute right-3 top-1/2 -translate-y-1/2 rounded-md p-0.5 text-slate-400 transition hover:text-slate-700 dark:hover:text-slate-200"
              >
                {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
              </button>
            </div>
          </div>

          <Button type="submit" size="lg" loading={submitting} className="mt-2 w-full">
            Sign In
            {!submitting && <ArrowRight className="h-4 w-4" />}
          </Button>
        </form>

        <div className="mt-6 rounded-xl border border-slate-200/80 bg-slate-50/80 px-4 py-3 text-[11px] leading-relaxed text-slate-600 dark:border-slate-800 dark:bg-navy-950/60 dark:text-slate-400">
          <p className="font-semibold text-navy-900 dark:text-slate-200">Session Security</p>
          <p className="mt-0.5">
            Local development accounts are unlocked exclusively via environment variables (`DEV_*_PASSWORD`). Failed sign-ins are rate-limited automatically.
          </p>
        </div>
      </div>
    </AuthLayout>
  );
}
