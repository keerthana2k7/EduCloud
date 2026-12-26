import React from 'react';
import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { BrandLogo } from '../components/ui/BrandLogo';

export function FullScreenLoader({ label = 'Verifying your session…' }) {
  return (
    <div className="flex min-h-screen flex-col items-center justify-center gap-4 bg-surface-light dark:bg-surface-dark">
      <BrandLogo />
      <div className="flex items-center gap-2.5 text-sm text-slate-500 dark:text-slate-400">
        <span className="h-4 w-4 animate-spin rounded-full border-2 border-brand-500 border-t-transparent" />
        <span>{label}</span>
      </div>
    </div>
  );
}

export function ProtectedRoute({ allowedRoles = [] }) {
  const { isAuthenticated, initializing, hasRole } = useAuth();
  const location = useLocation();

  if (initializing) {
    return <FullScreenLoader />;
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" state={{ from: location }} replace />;
  }

  if (allowedRoles.length > 0 && !hasRole(allowedRoles)) {
    return <Navigate to="/unauthorized" replace />;
  }

  return <Outlet />;
}

export function PublicOnlyRoute() {
  const { isAuthenticated, initializing, dashboardPath } = useAuth();

  if (initializing) {
    return <FullScreenLoader />;
  }

  if (isAuthenticated) {
    return <Navigate to={dashboardPath} replace />;
  }

  return <Outlet />;
}
