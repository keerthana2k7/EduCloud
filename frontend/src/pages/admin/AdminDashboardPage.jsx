import React, { useCallback, useEffect, useState } from 'react';
import {
  Users,
  GraduationCap,
  BookOpen,
  Building2,
  CalendarCheck2,
  AlertTriangle,
  ShieldCheck,
  RefreshCw,
} from 'lucide-react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  Cell,
} from 'recharts';
import { dashboardService } from '../../services/dashboardService';
import { announcementService } from '../../services/announcementService';
import { StatCard } from '../../components/ui/StatCard';
import { Card, CardContent, CardHeader } from '../../components/ui/Card';
import { Badge } from '../../components/ui/Badge';
import { Button } from '../../components/ui/Button';
import { DashboardSkeleton } from '../../components/ui/Skeleton';
import { EmptyState, ErrorState } from '../../components/ui/States';
import { AnnouncementsPanel } from '../../components/dashboard/AnnouncementsPanel';
import { useTheme } from '../../context/ThemeContext';
import { useAuth } from '../../context/AuthContext';
import { extractApiError, formatNumber, formatPercent } from '../../utils/format';

const BAR_COLORS = ['#4f46e5', '#6366f1', '#0ea5e9', '#14b8a6', '#254275', '#818cf8'];

export function AdminDashboardPage() {
  const { user } = useAuth();
  const { isDark } = useTheme();
  const [data, setData] = useState(null);
  const [announcements, setAnnouncements] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [announcementError, setAnnouncementError] = useState('');

  const loadDashboard = useCallback(async () => {
    setLoading(true);
    setError('');
    setAnnouncementError('');
    try {
      const [dashboardRes, announcementsRes] = await Promise.allSettled([
        dashboardService.getAdminDashboard(),
        announcementService.listVisible(),
      ]);

      if (dashboardRes.status === 'fulfilled') {
        setData(dashboardRes.value);
      } else {
        setError(extractApiError(dashboardRes.reason, 'Failed to load admin dashboard metrics.'));
      }

      if (announcementsRes.status === 'fulfilled') {
        setAnnouncements(Array.isArray(announcementsRes.value) ? announcementsRes.value : []);
      } else {
        setAnnouncementError(extractApiError(announcementsRes.reason, 'Could not load announcements.'));
      }
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadDashboard();
  }, [loadDashboard]);

  if (loading) {
    return <DashboardSkeleton />;
  }

  if (error || !data) {
    return (
      <ErrorState
        title="Admin Dashboard Unavailable"
        message={error || 'No dashboard metrics returned from the API.'}
        onRetry={loadDashboard}
      />
    );
  }

  const departmentData = data.studentsByDepartment || [];
  const attendancePct = Number(data.overallAttendancePercentage || 0);
  const attendanceHealthy = attendancePct >= 75;

  return (
    <div className="space-y-6 animate-fade-in">
      {/* Header */}
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-navy-900 dark:text-white">
            Welcome back, {user?.fullName?.split(' ')[0] || 'Admin'}
          </h1>
          <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">
            Live institutional snapshot across students, faculty, courses, attendance, and audit activity.
          </p>
        </div>
        <Button variant="secondary" size="sm" onClick={loadDashboard}>
          <RefreshCw className="h-3.5 w-3.5" />
          Refresh
        </Button>
      </div>

      {/* Primary KPI Grid */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard
          label="Students"
          value={formatNumber(data.activeStudents)}
          hint={`${formatNumber(data.totalStudents)} total enrolled profiles`}
          icon={GraduationCap}
          tone="brand"
          badge={<Badge tone="emerald">Active</Badge>}
        />
        <StatCard
          label="Faculty"
          value={formatNumber(data.activeFaculty)}
          hint={`${formatNumber(data.totalFaculty)} total faculty accounts`}
          icon={Users}
          tone="navy"
        />
        <StatCard
          label="Active Courses"
          value={formatNumber(data.activeCourses)}
          hint={`Across ${formatNumber(data.totalDepartments)} departments`}
          icon={BookOpen}
          tone="brand"
        />
        <StatCard
          label="Overall Attendance"
          value={formatPercent(attendancePct)}
          hint={`${formatNumber(data.lowAttendanceCount)} student alerts (< 75%)`}
          icon={CalendarCheck2}
          tone={attendanceHealthy ? 'emerald' : 'amber'}
          badge={
            data.lowAttendanceCount > 0 ? (
              <Badge tone="amber">{data.lowAttendanceCount} alerts</Badge>
            ) : (
              <Badge tone="emerald">Healthy</Badge>
            )
          }
        />
      </div>

      {/* Secondary Status Strip */}
      <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
        <Card className="flex items-center gap-4 p-4">
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-navy-50 text-navy-700 dark:bg-slate-800 dark:text-slate-200">
            <Building2 className="h-5 w-5" />
          </div>
          <div>
            <p className="text-xs text-slate-500 dark:text-slate-400">Departments</p>
            <p className="text-lg font-bold text-navy-900 dark:text-white">
              {formatNumber(data.totalDepartments)}
            </p>
          </div>
        </Card>
        <Card className="flex items-center gap-4 p-4">
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-amber-50 text-amber-600 dark:bg-amber-500/15 dark:text-amber-300">
            <AlertTriangle className="h-5 w-5" />
          </div>
          <div>
            <p className="text-xs text-slate-500 dark:text-slate-400">Low-Attendance Warnings</p>
            <p className="text-lg font-bold text-navy-900 dark:text-white">
              {formatNumber(data.lowAttendanceCount)}
            </p>
          </div>
        </Card>
        <Card className="flex items-center gap-4 p-4">
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-emerald-50 text-emerald-600 dark:bg-emerald-500/15 dark:text-emerald-300">
            <ShieldCheck className="h-5 w-5" />
          </div>
          <div>
            <p className="text-xs text-slate-500 dark:text-slate-400">Recorded Audit Events</p>
            <p className="text-lg font-bold text-navy-900 dark:text-white">
              {formatNumber(data.totalAuditEvents)}
            </p>
          </div>
        </Card>
      </div>

      {/* Main Analytics + Announcements */}
      <div className="grid grid-cols-1 gap-5 xl:grid-cols-3">
        <Card className="xl:col-span-2">
          <CardHeader
            title="Student Distribution by Department"
            subtitle="Active student headcount grouped by department code"
            action={<Badge tone="navy">{departmentData.length} departments</Badge>}
          />
          <CardContent>
            {departmentData.length === 0 ? (
              <EmptyState
                icon={Building2}
                title="No department distribution data"
                description="Add departments and enroll students to visualize institutional distribution."
              />
            ) : (
              <div className="h-72 w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart
                    data={departmentData}
                    margin={{ top: 12, right: 16, left: -12, bottom: 4 }}
                  >
                    <CartesianGrid
                      strokeDasharray="3 3"
                      vertical={false}
                      stroke={isDark ? 'rgba(148,163,184,0.12)' : 'rgba(15,30,61,0.08)'}
                    />
                    <XAxis
                      dataKey="departmentCode"
                      tick={{ fill: isDark ? '#94a3b8' : '#475569', fontSize: 12 }}
                      axisLine={false}
                      tickLine={false}
                    />
                    <YAxis
                      allowDecimals={false}
                      tick={{ fill: isDark ? '#94a3b8' : '#475569', fontSize: 12 }}
                      axisLine={false}
                      tickLine={false}
                    />
                    <Tooltip
                      cursor={{ fill: isDark ? 'rgba(99,102,241,0.08)' : 'rgba(79,70,229,0.06)' }}
                      contentStyle={{
                        backgroundColor: isDark ? '#0e1930' : '#ffffff',
                        borderColor: isDark ? '#334155' : '#e2e8f0',
                        borderRadius: '12px',
                        fontSize: '12px',
                        color: isDark ? '#f1f5f9' : '#0f1e3d',
                      }}
                      formatter={(val, _name, item) => [
                        `${val} students`,
                        item?.payload?.departmentName || 'Department',
                      ]}
                    />
                    <Bar dataKey="studentCount" radius={[8, 8, 0, 0]} maxBarSize={56}>
                      {departmentData.map((entry, idx) => (
                        <Cell key={entry.departmentCode} fill={BAR_COLORS[idx % BAR_COLORS.length]} />
                      ))}
                    </Bar>
                  </BarChart>
                </ResponsiveContainer>
              </div>
            )}
          </CardContent>
        </Card>

        <AnnouncementsPanel announcements={announcements} error={announcementError} />
      </div>
    </div>
  );
}
