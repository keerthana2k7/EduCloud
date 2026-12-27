import React, { useState } from 'react';
import { KeyRound, ShieldCheck, Moon, Sun, Mail, UserCheck } from 'lucide-react';
import { PageHeader } from '../../components/ui/PageHeader';
import { Card, CardContent, CardHeader } from '../../components/ui/Card';
import { Button } from '../../components/ui/Button';
import { Badge } from '../../components/ui/Badge';
import { ChangePasswordModal } from '../../components/ChangePasswordModal';
import { useAuth } from '../../context/AuthContext';
import { useTheme } from '../../context/ThemeContext';
import { getRoleLabel } from '../../utils/format';

export function AdminSettingsPage() {
  const { user, primaryRole } = useAuth();
  const { isDark, toggleTheme } = useTheme();
  const [passwordOpen, setPasswordOpen] = useState(false);

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="Platform Settings"
        subtitle="Account security, appearance preferences, and runtime session posture."
      />

      <div className="grid grid-cols-1 gap-5 lg:grid-cols-2">
        <Card>
          <CardHeader title="Account Information" subtitle="Authenticated administrator identity" />
          <CardContent className="space-y-4 text-xs">
            <div className="flex items-center justify-between border-b border-slate-100 pb-3 dark:border-slate-800">
              <span className="inline-flex items-center gap-2 text-slate-500"><UserCheck className="h-4 w-4" /> Full Name</span>
              <span className="font-semibold text-navy-900 dark:text-slate-100">{user?.fullName}</span>
            </div>
            <div className="flex items-center justify-between border-b border-slate-100 pb-3 dark:border-slate-800">
              <span className="inline-flex items-center gap-2 text-slate-500"><Mail className="h-4 w-4" /> Email</span>
              <span className="font-mono text-navy-900 dark:text-slate-100">{user?.email}</span>
            </div>
            <div className="flex items-center justify-between">
              <span className="inline-flex items-center gap-2 text-slate-500"><ShieldCheck className="h-4 w-4" /> Role</span>
              <Badge tone="brand">{getRoleLabel(primaryRole)}</Badge>
            </div>
            <Button variant="secondary" className="w-full" onClick={() => setPasswordOpen(true)}>
              <KeyRound className="h-4 w-4" />
              Change Password
            </Button>
          </CardContent>
        </Card>

        <Card>
          <CardHeader title="Appearance & Security Posture" subtitle="Local UI preferences and active protections" />
          <CardContent className="space-y-4 text-xs">
            <div className="flex items-center justify-between rounded-xl border border-slate-200/80 p-3.5 dark:border-slate-800">
              <div>
                <p className="font-semibold text-navy-900 dark:text-slate-100">Color Theme</p>
                <p className="text-[11px] text-slate-500">Current mode: {isDark ? 'Dark' : 'Light'}</p>
              </div>
              <Button variant="secondary" size="sm" onClick={toggleTheme}>
                {isDark ? <Sun className="h-3.5 w-3.5" /> : <Moon className="h-3.5 w-3.5" />}
                Switch
              </Button>
            </div>
            <ul className="space-y-2 text-[11px] text-slate-600 dark:text-slate-400">
              <li className="flex items-center justify-between">
                <span>Access token storage</span>
                <Badge tone="emerald">In-Memory Only</Badge>
              </li>
              <li className="flex items-center justify-between">
                <span>Refresh token rotation</span>
                <Badge tone="emerald">HttpOnly + Reuse Detection</Badge>
              </li>
              <li className="flex items-center justify-between">
                <span>CSRF protection</span>
                <Badge tone="emerald">Double-Submit Cookie</Badge>
              </li>
            </ul>
          </CardContent>
        </Card>
      </div>

      <ChangePasswordModal open={passwordOpen} onClose={() => setPasswordOpen(false)} />
    </div>
  );
}
