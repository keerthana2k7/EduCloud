import React, { useCallback, useEffect, useState } from 'react';
import { AlertTriangle, CalendarCheck2, Download, RefreshCw } from 'lucide-react';
import { courseService } from '../../services/academicService';
import { attendanceService, reportService } from '../../services/operationsService';
import { PageHeader } from '../../components/ui/PageHeader';
import { Card, CardHeader } from '../../components/ui/Card';
import { Button } from '../../components/ui/Button';
import { Badge } from '../../components/ui/Badge';
import { DataTable } from '../../components/ui/DataTable';
import { ErrorState } from '../../components/ui/States';
import { useToast } from '../../context/ToastContext';
import { extractApiError, formatPercent } from '../../utils/format';
import { todayIsoDate, triggerBlobDownload } from '../../utils/download';

const STATUS_TONES = { PRESENT: 'emerald', LATE: 'amber', ABSENT: 'rose' };

export function AdminAttendancePage() {
  const [threshold, setThreshold] = useState(75);
  const [warnings, setWarnings] = useState([]);
  const [warnLoading, setWarnLoading] = useState(true);
  const [warnError, setWarnError] = useState('');

  const [courses, setCourses] = useState([]);
  const [courseId, setCourseId] = useState('');
  const [date, setDate] = useState(todayIsoDate());
  const [records, setRecords] = useState([]);
  const [recLoading, setRecLoading] = useState(false);

  const [exporting, setExporting] = useState(false);
  const toast = useToast();

  useEffect(() => {
    courseService.search({ size: 100, active: true }).then((res) => {
      const list = res?.content || [];
      setCourses(list);
      if (list[0]) setCourseId(String(list[0].id));
    }).catch(() => {});
  }, []);

  const loadWarnings = useCallback(async () => {
    setWarnLoading(true);
    setWarnError('');
    try {
      const data = await attendanceService.listWarnings(Number(threshold) || 75);
      setWarnings(Array.isArray(data) ? data : []);
    } catch (err) {
      setWarnError(extractApiError(err, 'Failed to load low-attendance warnings.'));
    } finally {
      setWarnLoading(false);
    }
  }, [threshold]);

  const loadRecords = useCallback(async () => {
    if (!courseId || !date) return;
    setRecLoading(true);
    try {
      const data = await attendanceService.listByCourseAndDate(Number(courseId), date);
      setRecords(Array.isArray(data) ? data : []);
    } catch (err) {
      toast.error(extractApiError(err, 'Could not load attendance register.'));
    } finally {
      setRecLoading(false);
    }
  }, [courseId, date, toast]);

  useEffect(() => {
    loadWarnings();
  }, [loadWarnings]);

  useEffect(() => {
    loadRecords();
  }, [loadRecords]);

  async function handleExportWarnings() {
    setExporting(true);
    try {
      const res = await reportService.downloadAttendanceWarningsCsv(Number(threshold) || 75);
      triggerBlobDownload(res, 'educloud-attendance-warnings.csv');
      toast.success('Downloaded attendance warnings CSV.');
    } catch (err) {
      toast.error(extractApiError(err, 'Failed to export CSV.'));
    } finally {
      setExporting(false);
    }
  }

  const warningColumns = [
    {
      key: 'student',
      header: 'Student',
      render: (r) => (
        <div>
          <p className="font-medium text-navy-900 dark:text-slate-100">{r.studentName}</p>
          <p className="font-mono text-[11px] text-slate-500">{r.registrationNumber} · {r.departmentCode}</p>
        </div>
      ),
    },
    {
      key: 'course',
      header: 'Course',
      render: (r) => (
        <div>
          <span className="font-mono font-semibold text-brand-600 dark:text-brand-400">{r.courseCode}</span>{' '}
          <span>{r.courseName}</span>
        </div>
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
  ];

  const recordColumns = [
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
      key: 'status',
      header: 'Status',
      render: (r) => <Badge tone={STATUS_TONES[r.status] || 'slate'}>{r.status}</Badge>,
    },
    { key: 'remarks', header: 'Remarks', render: (r) => r.remarks || '—' },
    { key: 'markedByName', header: 'Marked By', render: (r) => r.markedByName || '—' },
  ];

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="Attendance Monitor"
        subtitle="Track low-attendance warnings and inspect daily course registers."
        actions={
          <>
            <Button variant="secondary" size="sm" onClick={handleExportWarnings} loading={exporting}>
              <Download className="h-3.5 w-3.5" />
              Export Warnings CSV
            </Button>
            <Button variant="secondary" size="sm" onClick={loadWarnings}>
              <RefreshCw className="h-3.5 w-3.5" />
              Refresh
            </Button>
          </>
        }
      />

      <Card>
        <CardHeader
          title="Low-Attendance Warnings"
          subtitle="Students falling below the configured minimum attendance threshold"
          action={
            <div className="flex items-center gap-2 text-xs">
              <label htmlFor="att-thresh" className="text-slate-500 dark:text-slate-400">Threshold %</label>
              <input
                id="att-thresh"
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
        {warnError ? (
          <div className="p-5"><ErrorState message={warnError} onRetry={loadWarnings} /></div>
        ) : (
          <DataTable
            columns={warningColumns}
            rows={warnings}
            keyField={(r) => `${r.studentId}-${r.courseId}`}
            loading={warnLoading}
            emptyIcon={AlertTriangle}
            emptyTitle="No attendance warnings"
            emptyDescription={`All tracked students are at or above ${threshold}%.`}
          />
        )}
      </Card>

      <Card>
        <CardHeader
          title="Daily Course Register Lookup"
          subtitle="Inspect recorded attendance for any course and date"
          action={
            <div className="flex flex-wrap items-center gap-2">
              <select
                className="ec-input w-56 py-1.5"
                value={courseId}
                onChange={(e) => setCourseId(e.target.value)}
              >
                {courses.map((c) => (
                  <option key={c.id} value={c.id}>{c.courseCode} — {c.courseName}</option>
                ))}
              </select>
              <input
                type="date"
                className="ec-input w-40 py-1.5"
                value={date}
                onChange={(e) => setDate(e.target.value)}
              />
            </div>
          }
        />
        <DataTable
          columns={recordColumns}
          rows={records}
          loading={recLoading}
          emptyIcon={CalendarCheck2}
          emptyTitle="No attendance marked on this date"
          emptyDescription="Choose another date or course to inspect recorded sessions."
        />
      </Card>
    </div>
  );
}
