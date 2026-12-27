import React, { useCallback, useEffect, useState } from 'react';
import { BookOpen, RefreshCw } from 'lucide-react';
import { enrollmentService } from '../../services/academicService';
import { PageHeader } from '../../components/ui/PageHeader';
import { Card } from '../../components/ui/Card';
import { Badge } from '../../components/ui/Badge';
import { Button } from '../../components/ui/Button';
import { EmptyState, ErrorState } from '../../components/ui/States';
import { Skeleton } from '../../components/ui/Skeleton';
import { extractApiError } from '../../utils/format';
import { formatDate } from '../../utils/download';

const STATUS_TONES = { ENROLLED: 'emerald', COMPLETED: 'brand', DROPPED: 'rose' };

export function StudentCoursesPage() {
  const [enrollments, setEnrollments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await enrollmentService.getMyEnrollments();
      setEnrollments(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load enrolled courses.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="My Courses"
        subtitle="Your active, completed, and historical course enrollments."
        badge={<Badge tone="navy">{enrollments.length} courses</Badge>}
        actions={
          <Button variant="secondary" size="sm" onClick={load}>
            <RefreshCw className="h-3.5 w-3.5" />
            Refresh
          </Button>
        }
      />

      {loading ? (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2 xl:grid-cols-3">
          {[1, 2, 3].map((i) => <Skeleton key={i} className="h-40 w-full rounded-2xl" />)}
        </div>
      ) : error ? (
        <ErrorState message={error} onRetry={load} />
      ) : enrollments.length === 0 ? (
        <EmptyState icon={BookOpen} title="No enrolled courses" description="Your enrolled courses will appear here." />
      ) : (
        <div className="grid grid-cols-1 gap-5 md:grid-cols-2 xl:grid-cols-3">
          {enrollments.map((item) => (
            <Card key={item.id} className="p-5">
              <div className="flex items-center justify-between gap-2">
                <Badge tone="brand" className="font-mono">{item.courseCode}</Badge>
                <Badge tone={STATUS_TONES[item.status] || 'slate'}>{item.status}</Badge>
              </div>
              <h3 className="mt-3 text-base font-semibold text-navy-900 dark:text-white">{item.courseName}</h3>
              <div className="mt-3 flex flex-wrap gap-x-4 gap-y-1 text-xs text-slate-500 dark:text-slate-400">
                <span>Dept: <strong className="text-navy-900 dark:text-slate-200">{item.departmentCode}</strong></span>
                <span>Sem {item.semester}</span>
                <span>{item.credits} credits</span>
              </div>
              <p className="mt-3 border-t border-slate-100 pt-3 text-[11px] text-slate-500 dark:border-slate-800">
                {item.academicYear} · Enrolled {formatDate(item.enrolledOn)}
              </p>
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}
