import React, { useCallback, useEffect, useState } from 'react';
import { Award, RefreshCw } from 'lucide-react';
import { markService } from '../../services/operationsService';
import { PageHeader } from '../../components/ui/PageHeader';
import { Card } from '../../components/ui/Card';
import { Badge } from '../../components/ui/Badge';
import { Button } from '../../components/ui/Button';
import { StatCard } from '../../components/ui/StatCard';
import { DataTable } from '../../components/ui/DataTable';
import { ErrorState } from '../../components/ui/States';
import { extractApiError, formatGpa, formatPercent } from '../../utils/format';
import { formatDate } from '../../utils/download';

export function StudentResultsPage() {
  const [marks, setMarks] = useState([]);
  const [transcript, setTranscript] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [m, t] = await Promise.all([markService.getMyMarks(), markService.getMyTranscript()]);
      setMarks(Array.isArray(m) ? m : []);
      setTranscript(t);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load exam results.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const passedCount = marks.filter((m) => m.passed).length;

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="Results & GPA"
        subtitle="Examination scores with server-computed 10-point CBCS grades."
        actions={
          <Button variant="secondary" size="sm" onClick={load}>
            <RefreshCw className="h-3.5 w-3.5" />
            Refresh
          </Button>
        }
      />

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
        <StatCard label="Cumulative GPA" value={formatGpa(transcript?.cgpa)} hint="10-point weighted scale" icon={Award} tone="brand" />
        <StatCard label="Total Credits" value={transcript?.totalCredits ?? '0'} icon={Award} tone="navy" />
        <StatCard label="Assessments Passed" value={`${passedCount} / ${marks.length}`} icon={Award} tone="emerald" />
      </div>

      {error ? (
        <ErrorState message={error} onRetry={load} />
      ) : (
        <Card>
          <DataTable
            loading={loading}
            rows={marks}
            emptyIcon={Award}
            emptyTitle="No graded results yet"
            emptyDescription="Marks entered by faculty will appear here automatically."
            columns={[
              {
                key: 'course',
                header: 'Course / Assessment',
                render: (r) => (
                  <div>
                    <p className="font-medium text-navy-900 dark:text-slate-100">{r.examinationTitle}</p>
                    <p className="text-[11px] text-slate-500">
                      <span className="font-mono font-semibold text-brand-600 dark:text-brand-400">{r.courseCode}</span> · {r.courseName}
                    </p>
                  </div>
                ),
              },
              { key: 'examType', header: 'Type', render: (r) => <Badge tone="navy">{r.examType}</Badge> },
              { key: 'examDate', header: 'Date', render: (r) => formatDate(r.examDate) },
              {
                key: 'score',
                header: 'Marks',
                align: 'center',
                render: (r) => <span className="font-mono font-semibold">{r.marksObtained} / {r.maxMarks}</span>,
              },
              { key: 'pct', header: '%', align: 'center', render: (r) => formatPercent(r.percentage) },
              {
                key: 'grade',
                header: 'Grade',
                align: 'right',
                render: (r) => <Badge tone={r.passed ? 'emerald' : 'rose'}>{r.gradeLetter} ({r.gradePoint})</Badge>,
              },
            ]}
          />
        </Card>
      )}
    </div>
  );
}
