import React, { useCallback, useEffect, useState } from 'react';
import { AlertTriangle, Download, RefreshCw } from 'lucide-react';
import { attendanceService, reportService } from '../../services/operationsService';
import { PageHeader } from '../../components/ui/PageHeader';
import { Card, CardHeader } from '../../components/ui/Card';
import { Button } from '../../components/ui/Button';
import { Badge } from '../../components/ui/Badge';
import { DataTable } from '../../components/ui/DataTable';
import { ErrorState } from '../../components/ui/States';
import { useToast } from '../../context/ToastContext';
import { extractApiError, formatPercent } from '../../utils/format';
import { triggerBlobDownload } from '../../utils/download';

export function FacultyReportsPage() {
  const [threshold, setThreshold] = useState(75);
  const [warnings, setWarnings] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [exporting, setExporting] = useState(false);
  const toast = useToast();

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await attendanceService.listWarnings(Number(threshold) || 75);
      setWarnings(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load performance warnings.'));
    } finally {
      setLoading(false);
    }
  }, [threshold]);

  useEffect(() => {
    load();
  }, [load]);

  async function handleExport() {
    setExporting(true);
    try {
      const res = await reportService.downloadAttendanceWarningsCsv(Number(threshold) || 75);
      triggerBlobDownload(res, 'educloud-attendance-warnings.csv');
      toast.success('Warnings CSV downloaded.');
    } catch (err) {
      toast.error(extractApiError(err, 'Could not export CSV.'));
    } finally {
      setExporting(false);
    }
  }

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="Performance & Attendance Reports"
        subtitle="Identify at-risk students across your assigned courses and export CSV summaries."
        actions={
          <>
            <Button variant="secondary" size="sm" onClick={handleExport} loading={exporting}>
              <Download className="h-3.5 w-3.5" />
              Export CSV
            </Button>
            <Button variant="secondary" size="sm" onClick={load}>
              <RefreshCw className="h-3.5 w-3.5" />
              Refresh
            </Button>
          </>
        }
      />

      <Card>
        <CardHeader
          title="Low-Attendance Alerts"
          subtitle="Filtered strictly to students in courses assigned to you"
          action={
            <div className="flex items-center gap-2 text-xs">
              <span className="text-slate-500">Threshold %</span>
              <input
                type="number"
                min={1}
                max={100}
                className="ec-input w-20 py-1.5"
                value={threshold}
                onChange={(e) => setThreshold(e.target.value)}
              />
            </div>
          }
        />
        {error ? (
          <div className="p-5"><ErrorState message={error} onRetry={load} /></div>
        ) : (
          <DataTable
            loading={loading}
            rows={warnings}
            keyField={(r) => `${r.studentId}-${r.courseId}`}
            emptyIcon={AlertTriangle}
            emptyTitle="All students meet the threshold"
            emptyDescription={`No students in your courses are below ${threshold}% attendance.`}
            columns={[
              {
                key: 'student',
                header: 'Student',
                render: (r) => (
                  <div>
                    <p className="font-medium text-navy-900 dark:text-slate-100">{r.studentName}</p>
                    <p className="font-mono text-[11px] text-slate-500">{r.registrationNumber}</p>
                  </div>
                ),
              },
              {
                key: 'course',
                header: 'Course',
                render: (r) => (
                  <span>
                    <span className="font-mono font-semibold text-brand-600 dark:text-brand-400">{r.courseCode}</span> · {r.courseName}
                  </span>
                ),
              },
              {
                key: 'sessions',
                header: 'Attended / Total',
                align: 'center',
                render: (r) => <span className="font-mono">{r.attendedSessions} / {r.totalSessions}</span>,
              },
              {
                key: 'percentage',
                header: 'Percentage',
                align: 'right',
                render: (r) => <Badge tone="amber">{formatPercent(r.percentage)}</Badge>,
              },
            ]}
          />
        )}
      </Card>
    </div>
  );
}
