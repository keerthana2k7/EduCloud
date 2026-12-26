import React, { useCallback, useEffect, useState } from 'react';
import {
  Award,
  BookOpen,
  CalendarCheck2,
  Megaphone,
  AlertTriangle,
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
  ReferenceLine,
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
import { useAuth } from '../../context/AuthContext';
import { useTheme } from '../../context/ThemeContext';
import { extractApiError, formatGpa, formatNumber, formatPercent } from '../../utils/format';

export function StudentDashboardPage() {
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
        dashboardService.getStudentDashboard(),
        announcementService.listVisible(),
      ]);

      if (dashboardRes.status === 'fulfilled') {
        setData(dashboardRes.value);
      } else {
        setError(extractApiError(dashboardRes.reason, 'Failed to load student dashboard.'));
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
        title="Student Dashboard Unavailable"
        message={error || 'No student dashboard data returned.'}
        onRetry={loadDashboard}
      />
    );
  }

  const courseAttendance = (data.courseAttendance || []).map((item) => ({
    ...item,
    numericPct: Number(item.percentage || 0),
  }));

  return (
    <div className="space-y-6 animate-fade-in">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <div className="flex flex-wrap items-center gap-2">
            <h1 className="text-2xl font-bold tracking-tight text-navy-900 dark:text-white">
              Welcome, {user?.fullName?.split(' ')[0] || 'Student'}
            </h1>
            {data.registrationNumber && (
              <Badge tone="navy" className="font-mono">
                {data.registrationNumber}
              </Badge>
            )}
          </div>
          <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">
            {data.departmentName || 'Department'} · Semester {data.semester || '—'} academic standing
          </p>
        </div>
        <Button variant="secondary" size="sm" onClick={loadDashboard}>
          <RefreshCw className="h-3.5 w-3.5" />
          Refresh
        </Button>
      </div>

      {/* Attendance Warning Banner */}
      {data.lowAttendanceWarning && (
        <div
          role="alert"
          className="flex items-start gap-3 rounded-2xl border border-amber-200 bg-amber-50 p-4 text-xs text-amber-900 dark:border-amber-500/30 dark:bg-amber-950/30 dark:text-amber-200"
        >
          <AlertTriangle className="mt-0.5 h-5 w-5 shrink-0 text-amber-600 dark:text-amber-400" />
          <div>
            <p className="font-semibold">Low Attendance Warning (&lt; 75%)</p>
            <p className="mt-0.5 leading-relaxed opacity-90">
              Your overall or course-level attendance has dropped below the 75% requirement. Review your course breakdown below and coordinate with your faculty advisor.
            </p>
          </div>
        </div>
      )}

      {/* KPI Cards */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard
          label="Cumulative GPA"
          value={formatGpa(data.cgpa)}
          hint="10-point CBCS weighted scale"
          icon={Award}
          tone="brand"
        />
        <StatCard
          label="Overall Attendance"
          value={formatPercent(data.overallAttendancePercentage)}
          hint={data.lowAttendanceWarning ? 'Below 75% requirement' : 'Meeting attendance criteria'}
          icon={CalendarCheck2}
          tone={data.lowAttendanceWarning ? 'amber' : 'emerald'}
          badge={
            data.lowAttendanceWarning ? (
              <Badge tone="amber">Warning</Badge>
            ) : (
              <Badge tone="emerald">Good</Badge>
            )
          }
        />
        <StatCard
          label="Enrolled Courses"
          value={formatNumber(data.enrolledCourseCount)}
          hint={`Semester ${data.semester || '—'}`}
          icon={BookOpen}
          tone="navy"
        />
        <StatCard
          label="Announcements"
          value={formatNumber(data.recentAnnouncementsCount)}
          hint="Active notices visible to you"
          icon={Megaphone}
          tone="brand"
        />
      </div>

      {/* Attendance Chart & Table + Announcements */}
      <div className="grid grid-cols-1 gap-5 xl:grid-cols-3">
        <div className="space-y-5 xl:col-span-2">
          <Card>
            <CardHeader
              title="Course Attendance Breakdown"
              subtitle="Percentage attended per course with the 75% minimum threshold line"
            />
            <CardContent>
              {courseAttendance.length === 0 ? (
                <EmptyState
                  icon={CalendarCheck2}
                  title="No attendance records yet"
                  description="Once faculty begin recording sessions, your course attendance percentages will appear here."
                />
              ) : (
                <div className="h-64 w-full">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart
                      data={courseAttendance}
                      margin={{ top: 12, right: 16, left: -12, bottom: 4 }}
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
                        domain={[0, 100]}
                        tickFormatter={(v) => `${v}%`}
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
                          `${Number(val).toFixed(1)}% (${item?.payload?.attendedSessions}/${item?.payload?.totalSessions})`,
                          item?.payload?.courseName || 'Course',
                        ]}
                      />
                      <ReferenceLine
                        y={75}
                        stroke="#f59e0b"
                        strokeDasharray="5 4"
                        label={{
                          value: '75% min',
                          position: 'insideTopRight',
                          fill: '#d97706',
                          fontSize: 11,
                        }}
                      />
                      <Bar dataKey="numericPct" radius={[8, 8, 0, 0]} maxBarSize={52}>
                        {courseAttendance.map((entry) => (
                          <Cell
                            key={entry.courseId}
                            fill={entry.lowAttendanceWarning ? '#f59e0b' : '#4f46e5'}
                          />
                        ))}
                      </Bar>
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              )}
            </CardContent>
          </Card>

          <Card>
            <CardHeader
              title="Attendance Register Summary"
              subtitle="Session-by-session totals per enrolled course"
            />
            <div className="overflow-x-auto">
              {courseAttendance.length === 0 ? (
                <div className="p-5">
                  <EmptyState
                    icon={BookOpen}
                    title="No courses recorded"
                    description="Enrolled courses with attendance sessions will be listed here."
                  />
                </div>
              ) : (
                <table className="w-full text-left text-xs">
                  <thead>
                    <tr className="border-b border-slate-100 bg-slate-50/70 text-[11px] uppercase tracking-wider text-slate-500 dark:border-slate-800 dark:bg-navy-950/50 dark:text-slate-400">
                      <th className="px-5 py-3 font-semibold">Course</th>
                      <th className="px-5 py-3 text-center font-semibold">Attended / Total</th>
                      <th className="px-5 py-3 text-right font-semibold">Percentage</th>
                      <th className="px-5 py-3 text-right font-semibold">Status</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80">
                    {courseAttendance.map((course) => (
                      <tr
                        key={course.courseId}
                        className="transition hover:bg-slate-50/80 dark:hover:bg-white/[0.02]"
                      >
                        <td className="px-5 py-3.5">
                          <div className="font-mono font-semibold text-brand-600 dark:text-brand-400">
                            {course.courseCode}
                          </div>
                          <div className="text-[11px] text-slate-500 dark:text-slate-400">
                            {course.courseName}
                          </div>
                        </td>
                        <td className="px-5 py-3.5 text-center font-mono text-slate-600 dark:text-slate-300">
                          {course.attendedSessions} / {course.totalSessions}
                        </td>
                        <td className="px-5 py-3.5 text-right font-semibold text-navy-900 dark:text-slate-100">
                          {formatPercent(course.numericPct)}
                        </td>
                        <td className="px-5 py-3.5 text-right">
                          <Badge tone={course.lowAttendanceWarning ? 'amber' : 'emerald'}>
                            {course.lowAttendanceWarning ? 'Low' : 'On Track'}
                          </Badge>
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
