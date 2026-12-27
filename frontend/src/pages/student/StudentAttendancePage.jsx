import React, { useCallback, useEffect, useState } from 'react';
import { CalendarCheck2, AlertTriangle, RefreshCw } from 'lucide-react';
import { attendanceService } from '../../services/operationsService';
import { PageHeader } from '../../components/ui/PageHeader';
import { Card, CardHeader } from '../../components/ui/Card';
import { Badge } from '../../components/ui/Badge';
import { Button } from '../../components/ui/Button';
import { StatCard } from '../../components/ui/StatCard';
import { DataTable } from '../../components/ui/DataTable';
import { DashboardSkeleton } from '../../components/ui/Skeleton';
import { ErrorState } from '../../components/ui/States';
import { extractApiError, formatPercent } from '../../utils/format';
import { formatDate } from '../../utils/download';

const STATUS_TONES = { PRESENT: 'emerald', LATE: 'amber', ABSENT: 'rose' };

export function StudentAttendancePage() {
  const [summary, setSummary] = useState(null);
  const [history, setHistory] = useState([]);
  const [courseFilter, setCourseFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [histLoading, setHistLoading] = useState(false);
  const [error, setError] = useState('');

  const loadSummary = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await attendanceService.getMySummary();
      setSummary(data);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load attendance summary.'));
    } finally {
      setLoading(false);
    }
  }, []);

  const loadHistory = useCallback(async () => {
    setHistLoading(true);
    try {
      const data = await attendanceService.getMyAttendance(courseFilter ? Number(courseFilter) : undefined);
      setHistory(Array.isArray(data) ? data : []);
    } catch {
      setHistory([]);
    } finally {
      setHistLoading(false);
    }
  }, [courseFilter]);

  useEffect(() => {
    loadSummary();
  }, [loadSummary]);

  useEffect(() => {
    loadHistory();
  }, [loadHistory]);

  if (loading) return <DashboardSkeleton />;
  if (error || !summary) return <ErrorState message={error} onRetry={loadSummary} />;

  const courses = summary.courses || [];

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="My Attendance"
        subtitle="Course-level percentages and full session-by-session history."
        actions={
          <Button variant="secondary" size="sm" onClick={() => { loadSummary(); loadHistory(); }}>
            <RefreshCw className="h-3.5 w-3.5" />
            Refresh
          </Button>
        }
      />

      {summary.hasWarning && (
        <div className="flex items-start gap-3 rounded-2xl border border-amber-200 bg-amber-50 p-4 text-xs text-amber-900 dark:border-amber-500/30 dark:bg-amber-950/30 dark:text-amber-200">
          <AlertTriangle className="mt-0.5 h-5 w-5 shrink-0 text-amber-600" />
          <p>One or more courses are below the {summary.warningThreshold || 75}% attendance threshold.</p>
        </div>
      )}

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
        <StatCard label="Overall Percentage" value={formatPercent(summary.overallPercentage)} icon={CalendarCheck2} tone={summary.hasWarning ? 'amber' : 'emerald'} />
        <StatCard label="Sessions Attended" value={summary.attendedSessions} icon={CalendarCheck2} tone="brand" />
        <StatCard label="Total Sessions" value={summary.totalSessions} icon={CalendarCheck2} tone="navy" />
      </div>

      <Card>
        <CardHeader title="Course Summary" subtitle="Breakdown per enrolled course" />
        <DataTable
          rows={courses}
          keyField="courseId"
          emptyTitle="No course attendance yet"
          columns={[
            {
              key: 'course',
              header: 'Course',
              render: (r) => (
                <div>
                  <span className="font-mono font-semibold text-brand-600 dark:text-brand-400">{r.courseCode}</span>{' '}
                  <span className="font-medium text-navy-900 dark:text-slate-100">{r.courseName}</span>
                </div>
              ),
            },
            { key: 'sessions', header: 'Attended / Total', align: 'center', render: (r) => <span className="font-mono">{r.attendedSessions} / {r.totalSessions}</span> },
            { key: 'percentage', header: 'Percentage', align: 'right', render: (r) => <span className="font-semibold">{formatPercent(r.percentage)}</span> },
            { key: 'status', header: 'Status', align: 'right', render: (r) => <Badge tone={r.lowAttendanceWarning ? 'amber' : 'emerald'}>{r.lowAttendanceWarning ? 'Warning' : 'On Track'}</Badge> },
          ]}
        />
      </Card>

      <Card>
        <CardHeader
          title="Session History"
          subtitle="Detailed attendance log"
          action={
            <select className="ec-input w-56 py-1.5" value={courseFilter} onChange={(e) => setCourseFilter(e.target.value)}>
              <option value="">All Courses</option>
              {courses.map((c) => <option key={c.courseId} value={c.courseId}>{c.courseCode} — {c.courseName}</option>)}
            </select>
          }
        />
        <DataTable
          loading={histLoading}
          rows={history}
          emptyTitle="No session records"
          columns={[
            { key: 'attendanceDate', header: 'Date', render: (r) => formatDate(r.attendanceDate) },
            { key: 'course', header: 'Course', render: (r) => <span className="font-mono font-semibold text-brand-600 dark:text-brand-400">{r.courseCode}</span> },
            { key: 'status', header: 'Status', render: (r) => <Badge tone={STATUS_TONES[r.status] || 'slate'}>{r.status}</Badge> },
            { key: 'remarks', header: 'Remarks', render: (r) => r.remarks || '—' },
            { key: 'markedByName', header: 'Faculty', render: (r) => r.markedByName || '—' },
          ]}
        />
      </Card>
    </div>
  );
}
