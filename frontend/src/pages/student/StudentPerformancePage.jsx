import React, { useCallback, useEffect, useState } from 'react';
import { TrendingUp, RefreshCw } from 'lucide-react';
import {
  ResponsiveContainer,
  LineChart,
  Line,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
} from 'recharts';
import { markService } from '../../services/operationsService';
import { PageHeader } from '../../components/ui/PageHeader';
import { Card, CardContent, CardHeader } from '../../components/ui/Card';
import { Button } from '../../components/ui/Button';
import { DashboardSkeleton } from '../../components/ui/Skeleton';
import { EmptyState, ErrorState } from '../../components/ui/States';
import { useTheme } from '../../context/ThemeContext';
import { extractApiError, formatGpa } from '../../utils/format';

export function StudentPerformancePage() {
  const { isDark } = useTheme();
  const [transcript, setTranscript] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      setTranscript(await markService.getMyTranscript());
    } catch (err) {
      setError(extractApiError(err, 'Failed to load performance analytics.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  if (loading) return <DashboardSkeleton />;
  if (error || !transcript) return <ErrorState message={error} onRetry={load} />;

  const semesterSeries = (transcript.semesters || []).map((s) => ({
    label: `Sem ${s.semester}`,
    sgpa: Number(s.sgpa || 0),
    credits: Number(s.credits || 0),
  }));

  const courseSeries = (transcript.semesters || []).flatMap((s) =>
    (s.courses || []).map((c) => ({
      courseCode: c.courseCode,
      courseName: c.courseName,
      percentage: Number(c.percentage || 0),
      gradePoint: Number(c.gradePoint || 0),
    }))
  );

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="Performance Analytics"
        subtitle={`Semester GPA progression and course score distribution · CGPA ${formatGpa(transcript.cgpa)}`}
        actions={
          <Button variant="secondary" size="sm" onClick={load}>
            <RefreshCw className="h-3.5 w-3.5" />
            Refresh
          </Button>
        }
      />

      <div className="grid grid-cols-1 gap-5 xl:grid-cols-2">
        <Card>
          <CardHeader title="SGPA Trend by Semester" subtitle="Weighted 10-point CBCS GPA trajectory" />
          <CardContent>
            {semesterSeries.length === 0 ? (
              <EmptyState icon={TrendingUp} title="No semester GPA data yet" />
            ) : (
              <div className="h-72 w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <LineChart data={semesterSeries} margin={{ top: 12, right: 16, left: -16, bottom: 4 }}>
                    <CartesianGrid strokeDasharray="3 3" vertical={false} stroke={isDark ? 'rgba(148,163,184,0.12)' : 'rgba(15,30,61,0.08)'} />
                    <XAxis dataKey="label" tick={{ fill: isDark ? '#94a3b8' : '#475569', fontSize: 12 }} axisLine={false} tickLine={false} />
                    <YAxis domain={[0, 10]} tick={{ fill: isDark ? '#94a3b8' : '#475569', fontSize: 12 }} axisLine={false} tickLine={false} />
                    <Tooltip
                      contentStyle={{
                        backgroundColor: isDark ? '#0e1930' : '#ffffff',
                        borderColor: isDark ? '#334155' : '#e2e8f0',
                        borderRadius: '12px',
                        fontSize: '12px',
                      }}
                    />
                    <Line type="monotone" dataKey="sgpa" stroke="#4f46e5" strokeWidth={3} dot={{ r: 5 }} name="SGPA" />
                  </LineChart>
                </ResponsiveContainer>
              </div>
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader title="Course Percentage Scores" subtitle="Overall percentage per graded course" />
          <CardContent>
            {courseSeries.length === 0 ? (
              <EmptyState icon={TrendingUp} title="No course scores yet" />
            ) : (
              <div className="h-72 w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={courseSeries} margin={{ top: 12, right: 16, left: -12, bottom: 4 }}>
                    <CartesianGrid strokeDasharray="3 3" vertical={false} stroke={isDark ? 'rgba(148,163,184,0.12)' : 'rgba(15,30,61,0.08)'} />
                    <XAxis dataKey="courseCode" tick={{ fill: isDark ? '#94a3b8' : '#475569', fontSize: 11 }} axisLine={false} tickLine={false} />
                    <YAxis domain={[0, 100]} tickFormatter={(v) => `${v}%`} tick={{ fill: isDark ? '#94a3b8' : '#475569', fontSize: 12 }} axisLine={false} tickLine={false} />
                    <Tooltip
                      contentStyle={{
                        backgroundColor: isDark ? '#0e1930' : '#ffffff',
                        borderColor: isDark ? '#334155' : '#e2e8f0',
                        borderRadius: '12px',
                        fontSize: '12px',
                      }}
                      formatter={(val, _n, item) => [`${Number(val).toFixed(1)}%`, item?.payload?.courseName || 'Course']}
                    />
                    <Bar dataKey="percentage" fill="#0ea5e9" radius={[8, 8, 0, 0]} maxBarSize={48} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            )}
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
