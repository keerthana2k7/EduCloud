import React, { useCallback, useEffect, useState } from 'react';
import { Download, FileBarChart2, RefreshCw, AlertTriangle } from 'lucide-react';
import { examinationService, reportService } from '../../services/operationsService';
import { PageHeader } from '../../components/ui/PageHeader';
import { Card, CardContent, CardHeader } from '../../components/ui/Card';
import { Button } from '../../components/ui/Button';
import { Badge } from '../../components/ui/Badge';
import { StatCard } from '../../components/ui/StatCard';
import { DashboardSkeleton } from '../../components/ui/Skeleton';
import { ErrorState } from '../../components/ui/States';
import { useToast } from '../../context/ToastContext';
import { extractApiError, formatNumber, formatPercent } from '../../utils/format';
import { triggerBlobDownload } from '../../utils/download';

export function AdminReportsPage() {
  const [threshold, setThreshold] = useState(75);
  const [analytics, setAnalytics] = useState(null);
  const [exams, setExams] = useState([]);
  const [selectedExamId, setSelectedExamId] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [downloading, setDownloading] = useState('');
  const toast = useToast();

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [rep, examList] = await Promise.all([
        reportService.getAnalytics(Number(threshold) || 75),
        examinationService.list(),
      ]);
      setAnalytics(rep);
      const list = Array.isArray(examList) ? examList : [];
      setExams(list);
      if (!selectedExamId && list[0]) setSelectedExamId(String(list[0].id));
    } catch (err) {
      setError(extractApiError(err, 'Failed to load analytics report.'));
    } finally {
      setLoading(false);
    }
  }, [threshold, selectedExamId]);

  useEffect(() => {
    load();
  }, [load]);

  async function downloadCsv(type) {
    setDownloading(type);
    try {
      if (type === 'students') {
        triggerBlobDownload(await reportService.downloadStudentsCsv(), 'educloud-students.csv');
      } else if (type === 'warnings') {
        triggerBlobDownload(
          await reportService.downloadAttendanceWarningsCsv(Number(threshold) || 75),
          'educloud-attendance-warnings.csv'
        );
      } else if (type === 'marks' && selectedExamId) {
        triggerBlobDownload(
          await reportService.downloadMarksCsv(Number(selectedExamId)),
          `educloud-marks-exam-${selectedExamId}.csv`
        );
      }
      toast.success('CSV export downloaded.');
    } catch (err) {
      toast.error(extractApiError(err, 'Failed to download CSV export.'));
    } finally {
      setDownloading('');
    }
  }

  if (loading) return <DashboardSkeleton />;
  if (error || !analytics) return <ErrorState message={error} onRetry={load} />;

  const summary = analytics.summary || {};
  const warnings = analytics.lowAttendanceWarnings || [];

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="Reports & CSV Exports"
        subtitle="Institutional analytics and formula-safe RFC-4180 CSV exports."
        actions={
          <Button variant="secondary" size="sm" onClick={load}>
            <RefreshCw className="h-3.5 w-3.5" />
            Refresh
          </Button>
        }
      />

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard label="Active Students" value={formatNumber(summary.activeStudents)} icon={FileBarChart2} tone="brand" />
        <StatCard label="Active Faculty" value={formatNumber(summary.activeFaculty)} icon={FileBarChart2} tone="navy" />
        <StatCard label="Overall Attendance" value={formatPercent(summary.overallAttendancePercentage)} icon={FileBarChart2} tone="emerald" />
        <StatCard
          label="Warnings"
          value={formatNumber(warnings.length)}
          hint={`Below ${analytics.warningThreshold}%`}
          icon={AlertTriangle}
          tone={warnings.length > 0 ? 'amber' : 'emerald'}
        />
      </div>

      <div className="grid grid-cols-1 gap-5 lg:grid-cols-3">
        <Card>
          <CardHeader title="Students Directory Export" subtitle="All student records with status & department" />
          <CardContent>
            <Button className="w-full" onClick={() => downloadCsv('students')} loading={downloading === 'students'}>
              <Download className="h-4 w-4" />
              Download students.csv
            </Button>
          </CardContent>
        </Card>

        <Card>
          <CardHeader title="Attendance Warnings Export" subtitle="Students below configured attendance %" />
          <CardContent className="space-y-3">
            <div className="flex items-center gap-2 text-xs">
              <span className="text-slate-500">Threshold %:</span>
              <input
                type="number"
                min={1}
                max={100}
                className="ec-input w-24 py-1.5"
                value={threshold}
                onChange={(e) => setThreshold(e.target.value)}
              />
            </div>
            <Button className="w-full" onClick={() => downloadCsv('warnings')} loading={downloading === 'warnings'}>
              <Download className="h-4 w-4" />
              Download warnings.csv
            </Button>
          </CardContent>
        </Card>

        <Card>
          <CardHeader title="Examination Marks Export" subtitle="Server-computed grades & grade points" />
          <CardContent className="space-y-3">
            <select
              className="ec-input py-1.5"
              value={selectedExamId}
              onChange={(e) => setSelectedExamId(e.target.value)}
            >
              <option value="">Select examination</option>
              {exams.map((ex) => (
                <option key={ex.id} value={ex.id}>
                  {ex.courseCode} — {ex.title}
                </option>
              ))}
            </select>
            <Button
              className="w-full"
              disabled={!selectedExamId}
              onClick={() => downloadCsv('marks')}
              loading={downloading === 'marks'}
            >
              <Download className="h-4 w-4" />
              Download marks.csv
            </Button>
          </CardContent>
        </Card>
      </div>

      <Card>
        <CardHeader
          title="Security Note"
          subtitle="All CSV exports neutralize spreadsheet formula injection server-side via CsvUtil."
          action={<Badge tone="emerald">Safe RFC-4180</Badge>}
        />
      </Card>
    </div>
  );
}
