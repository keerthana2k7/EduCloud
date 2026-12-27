import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { BookOpen, CalendarCheck2, Award, Users, RefreshCw } from 'lucide-react';
import { facultyService } from '../../services/academicService';
import { PageHeader } from '../../components/ui/PageHeader';
import { Card } from '../../components/ui/Card';
import { Badge } from '../../components/ui/Badge';
import { Button } from '../../components/ui/Button';
import { EmptyState, ErrorState } from '../../components/ui/States';
import { Skeleton } from '../../components/ui/Skeleton';
import { extractApiError } from '../../utils/format';

export function FacultyCoursesPage() {
  const [courses, setCourses] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await facultyService.getMyCourses();
      setCourses(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load assigned courses.'));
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
        title="Assigned Courses"
        subtitle="Your active teaching courses and quick shortcuts to attendance, roster, and marks."
        badge={<Badge tone="navy">{courses.length} assigned</Badge>}
        actions={
          <Button variant="secondary" size="sm" onClick={load}>
            <RefreshCw className="h-3.5 w-3.5" />
            Refresh
          </Button>
        }
      />

      {loading ? (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2 xl:grid-cols-3">
          {[1, 2, 3].map((i) => <Skeleton key={i} className="h-44 w-full rounded-2xl" />)}
        </div>
      ) : error ? (
        <ErrorState message={error} onRetry={load} />
      ) : courses.length === 0 ? (
        <EmptyState
          icon={BookOpen}
          title="No assigned courses"
          description="An administrator needs to assign courses to your faculty profile."
        />
      ) : (
        <div className="grid grid-cols-1 gap-5 md:grid-cols-2 xl:grid-cols-3">
          {courses.map((course) => (
            <Card key={course.assignmentId} className="flex flex-col justify-between p-5">
              <div>
                <div className="flex items-center justify-between gap-2">
                  <Badge tone="brand" className="font-mono">{course.courseCode}</Badge>
                  <Badge tone="navy">{course.departmentCode}</Badge>
                </div>
                <h3 className="mt-3 text-base font-semibold text-navy-900 dark:text-white">
                  {course.courseName}
                </h3>
                <p className="mt-1 text-xs text-slate-500 dark:text-slate-400">
                  Semester {course.semester} · {course.credits} credits · {course.academicYear}
                </p>
              </div>
              <div className="mt-5 flex flex-wrap gap-2 border-t border-slate-100 pt-4 dark:border-slate-800">
                <Link to={`/faculty/students?courseId=${course.courseId}`}>
                  <Button variant="secondary" size="sm"><Users className="h-3.5 w-3.5" /> Roster</Button>
                </Link>
                <Link to={`/faculty/attendance/mark?courseId=${course.courseId}`}>
                  <Button variant="secondary" size="sm"><CalendarCheck2 className="h-3.5 w-3.5" /> Attendance</Button>
                </Link>
                <Link to={`/faculty/marks?courseId=${course.courseId}`}>
                  <Button variant="secondary" size="sm"><Award className="h-3.5 w-3.5" /> Marks</Button>
                </Link>
              </div>
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}
