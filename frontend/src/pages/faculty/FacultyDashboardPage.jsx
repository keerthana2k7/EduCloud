import React, { useCallback, useEffect, useState } from 'react';
import { BookOpen, Users, AlertTriangle, Building2, RefreshCw } from 'lucide-react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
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
import { useAuth } from '../../context/AuthContext';
import { useTheme } from '../../context/ThemeContext';
import { extractApiError, formatNumber } from '../../utils/format';

export function FacultyDashboardPage() {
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
        dashboardService.getFacultyDashboard(),
        announcementService.listVisible(),
      ]);

      if (dashboardRes.status === 'fulfilled') {
        setData(dashboardRes.value);
      } else {
        setError(extractApiError(dashboardRes.reason, 'Failed to load faculty dashboard.'));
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
        title="Faculty Dashboard Unavailable"
        message={error || 'No faculty dashboard data returned.'}
        onRetry={loadDashboard}
      />
    );
  }

  const courses = data.courses || [];

  return (
    <div className="space-y-6 animate-fade-in">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <div className="flex flex-wrap items-center gap-2">
            <h1 className="text-2xl font-bold tracking-tight text-navy-900 dark:text-white">
              Welcome, {user?.fullName || 'Faculty'}
            </h1>
            {data.employeeCode && <Badge tone="navy">{data.employeeCode}</Badge>}
          </div>
          <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">
            {data.departmentName || 'Academic Department'} · Overview of assigned courses and enrolled cohorts.
          </p>
        </div>
        <Button variant="secondary" size="sm" onClick={loadDashboard}>
          <RefreshCw className="h-3.5 w-3.5" />
          Refresh
        </Button>
      </div>

      {/* KPIs */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard
          label="Assigned Courses"
          value={formatNumber(data.assignedCourseCount)}
          hint="Active teaching assignments"
          icon={BookOpen}
          tone="brand"
        />
        <StatCard
          label="Enrolled Students"
          value={formatNumber(data.totalEnrolledStudents)}
          hint="Across your assigned courses"
          icon={Users}
          tone="navy"
        />
        <StatCard
          label="Low Attendance Alerts"
          value={formatNumber(data.lowAttendanceStudentsCount)}
          hint="Students below 75% threshold"
          icon={AlertTriangle}
          tone={data.lowAttendanceStudentsCount > 0 ? 'amber' : 'emerald'}
          badge={
            data.lowAttendanceStudentsCount > 0 ? (
              <Badge tone="amber">Action Needed</Badge>
            ) : (
              <Badge tone="emerald">Clear</Badge>
            )
          }
        />
        <StatCard
          label="Department"
          value={data.departmentName ? data.departmentName.split(' ')[0] : '—'}
          hint={data.departmentName || 'Assigned department'}
          icon={Building2}
          tone="brand"
        />
      </div>

      {/* Course Chart + Announcements */}
      <div className="grid grid-cols-1 gap-5 xl:grid-cols-3">
        <div className="space-y-5 xl:col-span-2">
          <Card>
            <CardHeader
              title="Enrollment per Assigned Course"
              subtitle="Student headcount across your active course sections"
            />
            <CardContent>
              {courses.length === 0 ? (
                <EmptyState
                  icon={BookOpen}
                  title="No assigned courses yet"
                  description="Once an administrator assigns courses to your profile, enrollment charts will display here."
                />
              ) : (
                <div className="h-64 w-full">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart
                      data={courses}
                      margin={{ top: 10, right: 16, left: -12, bottom: 4 }}
                    >
                      <CartesianGrid
                        strokeDasharray="3 3"
                        vertical={false}
                        stroke={isDark ? 'rgba(148,163,184,0.12)' : 'rgba(15,30,61,0.08)'}
                      />
                      <XAxis
                        dataKey="courseCode"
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
                        }}
                        formatter={(val, _name, item) => [
                          `${val} enrolled`,
                          item?.payload?.courseName || 'Course',
                        ]}
                      />
                      <Bar dataKey="enrolledCount" fill="#4f46e5" radius={[8, 8, 0, 0]} maxBarSize={52} />
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              )}
            </CardContent>
          </Card>

          <Card>
            <CardHeader
              title="Assigned Courses"
              subtitle="Current semester and academic year teaching roster"
            />
            <div className="overflow-x-auto">
              {courses.length === 0 ? (
                <div className="p-5">
                  <EmptyState
                    icon={BookOpen}
                    title="No courses assigned"
                    description="Contact an administrator to assign courses."
                  />
                </div>
              ) : (
                <table className="w-full text-left text-xs">
                  <thead>
                    <tr className="border-b border-slate-100 bg-slate-50/70 text-[11px] uppercase tracking-wider text-slate-500 dark:border-slate-800 dark:bg-navy-950/50 dark:text-slate-400">
                      <th className="px-5 py-3 font-semibold">Code</th>
                      <th className="px-5 py-3 font-semibold">Course Name</th>
                      <th className="px-5 py-3 font-semibold">Semester</th>
                      <th className="px-5 py-3 font-semibold">Academic Year</th>
                      <th className="px-5 py-3 text-right font-semibold">Enrolled</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80">
                    {courses.map((course) => (
                      <tr
                        key={course.courseId}
                        className="transition hover:bg-slate-50/80 dark:hover:bg-white/[0.02]"
                      >
                        <td className="px-5 py-3.5 font-mono font-semibold text-brand-600 dark:text-brand-400">
                          {course.courseCode}
                        </td>
                        <td className="px-5 py-3.5 font-medium text-navy-900 dark:text-slate-100">
                          {course.courseName}
                        </td>
                        <td className="px-5 py-3.5 text-slate-600 dark:text-slate-300">
                          Sem {course.semester}
                        </td>
                        <td className="px-5 py-3.5 text-slate-600 dark:text-slate-300">
                          {course.academicYear}
                        </td>
                        <td className="px-5 py-3.5 text-right">
                          <Badge tone="navy">{formatNumber(course.enrolledCount)}</Badge>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </div>
          </Card>
        </div>

        <AnnouncementsPanel announcements={announcements} error={announcementError} />
      </div>
    </div>
  );
}
