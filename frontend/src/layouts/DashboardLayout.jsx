import React, { useMemo, useState } from 'react';
import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import {
  ChevronRight,
  KeyRound,
  LogOut,
  Menu,
  PanelLeftClose,
  PanelLeftOpen,
  ShieldAlert,
  X,
} from 'lucide-react';
import { BrandLogo } from '../components/ui/BrandLogo';
import { ThemeToggle } from '../components/ui/ThemeToggle';
import { Badge } from '../components/ui/Badge';
import { Button } from '../components/ui/Button';
import { ChangePasswordModal } from '../components/ChangePasswordModal';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { ROLE_NAVIGATION } from '../utils/navigation';
import { cn, getInitials, getRoleLabel } from '../utils/format';

function buildBreadcrumbs(pathname) {
  const segments = pathname.split('/').filter(Boolean);
  return segments.map((segment, index) => {
    const label = segment
      .replace(/-/g, ' ')
      .replace(/\b\w/g, (c) => c.toUpperCase());
    const path = `/${segments.slice(0, index + 1).join('/')}`;
    return { label, path, isLast: index === segments.length - 1 };
  });
}

export function DashboardLayout() {
  const [sidebarCollapsed, setSidebarCollapsed] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);
  const [passwordModalOpen, setPasswordModalOpen] = useState(false);

  const { user, primaryRole, dashboardPath, logout } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();
  const toast = useToast();

  const navItems = useMemo(() => ROLE_NAVIGATION[primaryRole] || [], [primaryRole]);
  const groupedSections = useMemo(() => {
    const groups = [];
    for (const item of navItems) {
      let group = groups.find((g) => g.section === item.section);
      if (!group) {
        group = { section: item.section, items: [] };
        groups.push(group);
      }
      group.items.push(item);
    }
    return groups;
  }, [navItems]);

  const breadcrumbs = useMemo(() => buildBreadcrumbs(location.pathname), [location.pathname]);

  async function handleLogout() {
    await logout();
    toast.info('You have been signed out safely.', 'Signed Out');
    navigate('/login', { replace: true });
  }

  function renderSidebarContent({ mobile = false } = {}) {
    const collapsed = !mobile && sidebarCollapsed;

    return (
      <div className="flex h-full flex-col bg-navy-950 text-slate-300">
        {/* Header */}
        <div
          className={cn(
            'flex h-16 shrink-0 items-center border-b border-white/10 px-4',
            collapsed ? 'justify-center' : 'justify-between'
          )}
        >
          <Link
            to={dashboardPath}
            onClick={() => mobile && setMobileOpen(false)}
            className="focus:outline-none"
          >
            <BrandLogo collapsed={collapsed} inverted />
          </Link>
          {mobile && (
            <button
              type="button"
              onClick={() => setMobileOpen(false)}
              aria-label="Close navigation menu"
              className="rounded-lg p-1.5 text-slate-400 hover:bg-white/10 hover:text-white"
            >
              <X className="h-5 w-5" />
            </button>
          )}
        </div>

        {/* Navigation Links */}
        <nav className="flex-1 space-y-5 overflow-y-auto px-3 py-4" aria-label="Primary navigation">
          {groupedSections.map((group) => (
            <div key={group.section}>
              {!collapsed && (
                <p className="mb-1.5 px-3 text-[10px] font-semibold uppercase tracking-widest text-slate-500">
                  {group.section}
                </p>
              )}
              <ul className="space-y-1">
                {group.items.map((item) => {
                  const Icon = item.icon;
                  return (
                    <li key={item.to}>
                      <NavLink
                        to={item.to}
                        onClick={() => mobile && setMobileOpen(false)}
                        title={collapsed ? item.label : undefined}
                        className={({ isActive }) =>
                          cn(
                            'group flex items-center gap-3 rounded-xl px-3 py-2.5 text-xs font-medium transition',
                            collapsed && 'justify-center px-2',
                            isActive
                              ? 'bg-brand-600 text-white shadow-sm'
                              : 'text-slate-300/85 hover:bg-white/10 hover:text-white'
                          )
                        }
                      >
                        <Icon className="h-4 w-4 shrink-0" />
                        {!collapsed && (
                          <>
                            <span className="truncate">{item.label}</span>
                            {item.phase === 7 && (
                              <span className="ml-auto rounded-md bg-white/10 px-1.5 py-0.5 text-[9px] font-semibold uppercase tracking-wide text-slate-300/80">
                                M7
                              </span>
                            )}
                          </>
                        )}
                      </NavLink>
                    </li>
                  );
                })}
              </ul>
            </div>
          ))}
        </nav>

        {/* User Footer */}
        <div className="border-t border-white/10 p-3">
          <div
            className={cn(
              'flex items-center gap-2.5 rounded-xl bg-white/5 p-2.5',
              collapsed && 'justify-center p-2'
            )}
          >
            <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-gradient-to-br from-brand-500 to-sky-500 text-xs font-bold text-white">
              {getInitials(user?.fullName)}
            </div>
            {!collapsed && (
              <div className="min-w-0 flex-1">
                <p className="truncate text-xs font-semibold text-white">{user?.fullName}</p>
                <p className="truncate text-[11px] text-slate-400">{getRoleLabel(primaryRole)}</p>
              </div>
            )}
          </div>
          <div className={cn('mt-2 flex gap-1.5', collapsed ? 'flex-col' : 'flex-row')}>
            <button
              type="button"
              onClick={() => {
                setMobileOpen(false);
                setPasswordModalOpen(true);
              }}
              title="Change Password"
              className={cn(
                'flex flex-1 items-center justify-center gap-1.5 rounded-lg bg-white/5 px-2.5 py-2 text-[11px] font-medium text-slate-300 transition hover:bg-white/10 hover:text-white'
              )}
            >
              <KeyRound className="h-3.5 w-3.5 shrink-0" />
              {!collapsed && <span>Password</span>}
            </button>
            <button
              type="button"
              onClick={handleLogout}
              title="Sign Out"
              className="flex flex-1 items-center justify-center gap-1.5 rounded-lg bg-rose-500/15 px-2.5 py-2 text-[11px] font-medium text-rose-200 transition hover:bg-rose-500/25 hover:text-white"
            >
              <LogOut className="h-3.5 w-3.5 shrink-0" />
              {!collapsed && <span>Logout</span>}
            </button>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="flex min-h-screen bg-surface-light dark:bg-surface-dark">
      {/* Desktop Sidebar */}
      <aside
        className={cn(
          'hidden shrink-0 border-r border-slate-800/40 transition-all duration-200 lg:sticky lg:top-0 lg:block lg:h-screen',
          sidebarCollapsed ? 'lg:w-[76px]' : 'lg:w-64'
        )}
      >
        {renderSidebarContent()}
      </aside>

      {/* Mobile Drawer */}
      {mobileOpen && (
        <div className="fixed inset-0 z-50 flex lg:hidden">
          <div
            className="fixed inset-0 bg-navy-950/60 backdrop-blur-sm"
            onClick={() => setMobileOpen(false)}
          />
          <aside className="relative z-10 h-full w-72 max-w-[85vw] shadow-elevated">
            {renderSidebarContent({ mobile: true })}
          </aside>
        </div>
      )}

      {/* Main Column */}
      <div className="flex min-w-0 flex-1 flex-col">
        {/* Topbar */}
        <header className="sticky top-0 z-30 flex h-16 shrink-0 items-center justify-between gap-4 border-b border-slate-200/80 bg-white/85 px-4 backdrop-blur-md dark:border-slate-800/80 dark:bg-surface-dark/85 sm:px-6">
          <div className="flex min-w-0 items-center gap-3">
            {/* Mobile menu toggle */}
            <button
              type="button"
              onClick={() => setMobileOpen(true)}
              aria-label="Open navigation menu"
              className="inline-flex h-9 w-9 items-center justify-center rounded-xl border border-slate-200 text-slate-600 hover:bg-slate-100 dark:border-slate-700 dark:text-slate-300 dark:hover:bg-slate-800 lg:hidden"
            >
              <Menu className="h-4 w-4" />
            </button>

            {/* Desktop collapse toggle */}
            <button
              type="button"
              onClick={() => setSidebarCollapsed((c) => !c)}
              aria-label={sidebarCollapsed ? 'Expand sidebar' : 'Collapse sidebar'}
              className="hidden h-9 w-9 items-center justify-center rounded-xl border border-slate-200 text-slate-600 transition hover:bg-slate-100 hover:text-navy-900 dark:border-slate-700 dark:text-slate-300 dark:hover:bg-slate-800 dark:hover:text-white lg:inline-flex"
            >
              {sidebarCollapsed ? (
                <PanelLeftOpen className="h-4 w-4" />
              ) : (
                <PanelLeftClose className="h-4 w-4" />
              )}
            </button>

            {/* Breadcrumbs */}
            <nav aria-label="Breadcrumb" className="flex min-w-0 items-center gap-1.5 text-xs">
              <Link
                to={dashboardPath}
                className="hidden font-medium text-slate-500 transition hover:text-brand-600 dark:text-slate-400 dark:hover:text-brand-400 sm:inline"
              >
                EduCloud
              </Link>
              {breadcrumbs.map((crumb) => (
                <React.Fragment key={crumb.path}>
                  <ChevronRight className="hidden h-3.5 w-3.5 shrink-0 text-slate-400 sm:inline" />
                  {crumb.isLast ? (
                    <span className="truncate font-semibold text-navy-900 dark:text-white">
                      {crumb.label}
                    </span>
                  ) : (
                    <span className="truncate text-slate-500 dark:text-slate-400">
                      {crumb.label}
                    </span>
                  )}
                </React.Fragment>
              ))}
            </nav>
          </div>

          <div className="flex items-center gap-2.5">
            <Badge tone="brand" className="hidden sm:inline-flex">
              {getRoleLabel(primaryRole)}
            </Badge>
            <ThemeToggle />
            <Button
              variant="ghost"
              size="sm"
              onClick={handleLogout}
              className="hidden text-slate-600 sm:inline-flex dark:text-slate-300"
            >
              <LogOut className="h-3.5 w-3.5" />
              Logout
            </Button>
          </div>
        </header>

        {/* Must Change Password Banner */}
        {user?.mustChangePassword && (
          <div className="border-b border-amber-200 bg-amber-50 px-4 py-2.5 dark:border-amber-500/30 dark:bg-amber-950/30 sm:px-6">
            <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-2 text-xs text-amber-900 dark:text-amber-200">
              <div className="flex items-center gap-2">
                <ShieldAlert className="h-4 w-4 shrink-0 text-amber-600 dark:text-amber-400" />
                <span>
                  <strong>Security Notice:</strong> Please update your temporary password to continue securely.
                </span>
              </div>
              <Button size="sm" variant="secondary" onClick={() => setPasswordModalOpen(true)}>
                Change Now
              </Button>
            </div>
          </div>
        )}

        {/* Active Page */}
        <main className="mx-auto w-full max-w-7xl flex-1 px-4 py-6 sm:px-6 lg:px-8">
          <Outlet />
        </main>
      </div>

      <ChangePasswordModal
        open={passwordModalOpen}
        onClose={() => setPasswordModalOpen(false)}
      />
    </div>
  );
}
