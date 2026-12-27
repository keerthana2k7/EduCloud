import React, { useEffect, useState } from 'react';
import { KeyRound, Building2, Mail, Phone, Award, Calendar } from 'lucide-react';
import { facultyService } from '../../services/academicService';
import { PageHeader } from '../../components/ui/PageHeader';
import { Card, CardContent, CardHeader } from '../../components/ui/Card';
import { Badge } from '../../components/ui/Badge';
import { Button } from '../../components/ui/Button';
import { DashboardSkeleton } from '../../components/ui/Skeleton';
import { ErrorState } from '../../components/ui/States';
import { ChangePasswordModal } from '../../components/ChangePasswordModal';
import { extractApiError } from '../../utils/format';
import { formatDate } from '../../utils/download';

export function FacultyProfilePage() {
  const [profile, setProfile] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [passwordOpen, setPasswordOpen] = useState(false);

  useEffect(() => {
    facultyService
      .getMe()
      .then(setProfile)
      .catch((err) => setError(extractApiError(err, 'Failed to load profile.')))
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <DashboardSkeleton />;
  if (error || !profile) return <ErrorState message={error} />;

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="My Profile"
        subtitle="Your institutional faculty identity and account security."
        badge={<Badge tone="emerald">{profile.status}</Badge>}
        actions={
          <Button variant="secondary" size="sm" onClick={() => setPasswordOpen(true)}>
            <KeyRound className="h-3.5 w-3.5" />
            Change Password
          </Button>
        }
      />

      <Card className="max-w-3xl">
        <CardHeader title={profile.fullName} subtitle={`${profile.designation} · ${profile.employeeCode}`} />
        <CardContent className="grid grid-cols-1 gap-5 text-xs sm:grid-cols-2">
          <div className="flex items-start gap-3">
            <Mail className="mt-0.5 h-4 w-4 text-brand-500" />
            <div>
              <p className="text-slate-500">Email</p>
              <p className="font-mono font-medium text-navy-900 dark:text-slate-100">{profile.email}</p>
            </div>
          </div>
          <div className="flex items-start gap-3">
            <Phone className="mt-0.5 h-4 w-4 text-brand-500" />
            <div>
              <p className="text-slate-500">Phone</p>
              <p className="font-medium text-navy-900 dark:text-slate-100">{profile.phone || 'Not provided'}</p>
            </div>
          </div>
          <div className="flex items-start gap-3">
            <Building2 className="mt-0.5 h-4 w-4 text-brand-500" />
            <div>
              <p className="text-slate-500">Department</p>
              <p className="font-medium text-navy-900 dark:text-slate-100">
                {profile.departmentName} ({profile.departmentCode})
              </p>
            </div>
          </div>
          <div className="flex items-start gap-3">
            <Award className="mt-0.5 h-4 w-4 text-brand-500" />
            <div>
              <p className="text-slate-500">Qualification</p>
              <p className="font-medium text-navy-900 dark:text-slate-100">{profile.qualification || '—'}</p>
            </div>
          </div>
          <div className="flex items-start gap-3">
            <Calendar className="mt-0.5 h-4 w-4 text-brand-500" />
            <div>
              <p className="text-slate-500">Joining Date</p>
              <p className="font-medium text-navy-900 dark:text-slate-100">{formatDate(profile.joiningDate)}</p>
            </div>
          </div>
        </CardContent>
      </Card>

      <ChangePasswordModal open={passwordOpen} onClose={() => setPasswordOpen(false)} />
    </div>
  );
}
