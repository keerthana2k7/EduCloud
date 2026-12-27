import React, { useCallback, useEffect, useState } from 'react';
import { Printer, RefreshCw, FileText } from 'lucide-react';
import { markService } from '../../services/operationsService';
import { PageHeader } from '../../components/ui/PageHeader';
import { Card, CardContent } from '../../components/ui/Card';
import { Badge } from '../../components/ui/Badge';
import { Button } from '../../components/ui/Button';
import { BrandLogo } from '../../components/ui/BrandLogo';
import { DashboardSkeleton } from '../../components/ui/Skeleton';
import { EmptyState, ErrorState } from '../../components/ui/States';
import { extractApiError, formatGpa, formatPercent } from '../../utils/format';

export function StudentTranscriptPage() {
  const [transcript, setTranscript] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      setTranscript(await markService.getMyTranscript());
    } catch (err) {
      setError(extractApiError(err, 'Failed to load academic transcript.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  if (loading) return <DashboardSkeleton />;
  if (error || !transcript) return <ErrorState message={error} onRetry={load} />;

  const semesters = transcript.semesters || [];

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="Academic Transcript"
        subtitle="Unofficial semester-wise CBCS grade sheet — ready to print or save as PDF."
        actions={
          <>
            <Button variant="secondary" size="sm" onClick={load}>
              <RefreshCw className="h-3.5 w-3.5" />
              Refresh
            </Button>
            <Button size="sm" onClick={() => window.print()}>
              <Printer className="h-4 w-4" />
              Print / Save PDF
            </Button>
          </>
        }
      />

      <Card className="overflow-hidden">
        {/* Institutional Header */}
        <div className="border-b border-slate-200 bg-slate-50/70 p-6 dark:border-slate-800 dark:bg-navy-950/60">
          <div className="flex flex-wrap items-start justify-between gap-4">
            <div>
              <BrandLogo />
              <p className="mt-2 text-xs font-semibold uppercase tracking-widest text-slate-500 dark:text-slate-400">
                Statement of Academic Performance (CBCS 10-Point Scale)
              </p>
            </div>
            <div className="text-right text-xs">
              <p className="text-slate-500">Generated</p>
              <p className="font-mono font-semibold text-navy-900 dark:text-slate-100">
                {new Date().toLocaleDateString('en-US', { year: 'numeric', month: 'long', day: 'numeric' })}
              </p>
            </div>
          </div>

          <div className="mt-6 grid grid-cols-2 gap-4 rounded-xl border border-slate-200/80 bg-white p-4 text-xs dark:border-slate-800 dark:bg-surface-darkCard sm:grid-cols-4">
            <div>
              <p className="text-slate-500">Student Name</p>
              <p className="mt-0.5 font-semibold text-navy-900 dark:text-white">{transcript.studentName}</p>
            </div>
            <div>
              <p className="text-slate-500">Registration No.</p>
              <p className="mt-0.5 font-mono font-semibold text-brand-600 dark:text-brand-400">{transcript.registrationNumber}</p>
            </div>
            <div>
              <p className="text-slate-500">Department</p>
              <p className="mt-0.5 font-semibold text-navy-900 dark:text-white">{transcript.departmentName} ({transcript.departmentCode})</p>
            </div>
            <div>
              <p className="text-slate-500">Cumulative GPA</p>
              <p className="mt-0.5 text-lg font-bold text-brand-600 dark:text-brand-400">{formatGpa(transcript.cgpa)}</p>
            </div>
          </div>
        </div>

        <CardContent className="space-y-6 p-6">
          {semesters.length === 0 ? (
            <EmptyState
              icon={FileText}
              title="No graded semesters yet"
              description="Your semester-wise transcript entries will appear once exam marks are published."
            />
          ) : (
            semesters.map((sem) => (
              <div key={sem.semester} className="overflow-hidden rounded-xl border border-slate-200 dark:border-slate-800">
                <div className="flex flex-wrap items-center justify-between gap-2 bg-slate-50 px-4 py-2.5 text-xs dark:bg-navy-950/60">
                  <span className="font-bold text-navy-900 dark:text-white">Semester {sem.semester}</span>
                  <div className="flex items-center gap-3">
                    <span className="text-slate-500">Credits: <strong>{sem.credits}</strong></span>
                    <Badge tone="brand">SGPA {formatGpa(sem.sgpa)}</Badge>
                  </div>
                </div>
                <table className="w-full text-left text-xs">
                  <thead>
                    <tr className="border-y border-slate-100 text-[10px] uppercase tracking-wider text-slate-500 dark:border-slate-800">
                      <th className="px-4 py-2 font-semibold">Code</th>
                      <th className="px-4 py-2 font-semibold">Course Title</th>
                      <th className="px-4 py-2 text-center font-semibold">Credits</th>
                      <th className="px-4 py-2 text-center font-semibold">Score %</th>
                      <th className="px-4 py-2 text-center font-semibold">Grade</th>
                      <th className="px-4 py-2 text-right font-semibold">Points</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 dark:divide-slate-800/70">
                    {(sem.courses || []).map((course) => (
                      <tr key={course.courseId}>
                        <td className="px-4 py-2.5 font-mono font-semibold text-brand-600 dark:text-brand-400">{course.courseCode}</td>
                        <td className="px-4 py-2.5 font-medium text-navy-900 dark:text-slate-100">{course.courseName}</td>
                        <td className="px-4 py-2.5 text-center font-mono">{course.credits}</td>
                        <td className="px-4 py-2.5 text-center font-mono">{formatPercent(course.percentage)}</td>
                        <td className="px-4 py-2.5 text-center">
                          <Badge tone={course.passed ? 'emerald' : 'rose'}>{course.gradeLetter}</Badge>
                        </td>
                        <td className="px-4 py-2.5 text-right font-mono font-semibold">{course.gradePoint}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ))
          )}

          <div className="flex flex-wrap items-center justify-between gap-3 border-t border-slate-200 pt-4 text-xs text-slate-500 dark:border-slate-800">
            <span>Total Credits Earned: <strong className="text-navy-900 dark:text-white">{transcript.totalCredits ?? 0}</strong></span>
            <span>Overall CGPA: <strong className="text-brand-600 dark:text-brand-400">{formatGpa(transcript.cgpa)} / 10.00</strong></span>
          </div>
        </CardContent>
      </Card>
    </div>
  );
}
