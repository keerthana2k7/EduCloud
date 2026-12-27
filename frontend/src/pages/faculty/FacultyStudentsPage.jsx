import React, { useCallback, useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { GraduationCap, RefreshCw, Search } from 'lucide-react';
import { enrollmentService, facultyService } from '../../services/academicService';
import { PageHeader } from '../../components/ui/PageHeader';
import { Card } from '../../components/ui/Card';
import { Button } from '../../components/ui/Button';
import { Badge } from '../../components/ui/Badge';
import { DataTable } from '../../components/ui/DataTable';
import { ErrorState } from '../../components/ui/States';
import { extractApiError } from '../../utils/format';
import { formatDate } from '../../utils/download';

export function FacultyStudentsPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const [courses, setCourses] = useState([]);
  const [courseId, setCourseId] = useState(searchParams.get('courseId') || '');
  const [students, setStudents] = useState([]);
  const [query, setQuery] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    facultyService.getMyCourses().then((list) => {
      const arr = Array.isArray(list) ? list : [];
      setCourses(arr);
      if (!courseId && arr[0]) {
        setCourseId(String(arr[0].courseId));
      }
    }).catch(() => {});
  }, [courseId]);

  const loadRoster = useCallback(async () => {
    if (!courseId) {
      setStudents([]);
      return;
    }
    setLoading(true);
    setError('');
    try {
      const data = await enrollmentService.listByCourse(Number(courseId));
      setStudents(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load enrolled students.'));
    } finally {
      setLoading(false);
    }
  }, [courseId]);

  useEffect(() => {
    loadRoster();
  }, [loadRoster]);

  const filtered = students.filter((s) => {
    if (!query.trim()) return true;
    const q = query.toLowerCase();
    return s.studentName?.toLowerCase().includes(q) || s.registrationNumber?.toLowerCase().includes(q);
  });

  const columns = [
    {
      key: 'registrationNumber',
      header: 'Reg. No',
      render: (r) => <span className="font-mono font-semibold text-brand-600 dark:text-brand-400">{r.registrationNumber}</span>,
    },
    {
      key: 'studentName',
      header: 'Student Name',
      render: (r) => <span className="font-medium text-navy-900 dark:text-slate-100">{r.studentName}</span>,
    },
    { key: 'departmentCode', header: 'Dept', render: (r) => <Badge tone="navy">{r.departmentCode}</Badge> },
    { key: 'academicYear', header: 'Academic Year', render: (r) => <span className="font-mono">{r.academicYear}</span> },
    { key: 'enrolledOn', header: 'Enrolled On', render: (r) => formatDate(r.enrolledOn) },
    { key: 'status', header: 'Status', render: (r) => <Badge tone="emerald">{r.status}</Badge> },
  ];

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="Student Roster"
        subtitle="Students actively enrolled in your assigned courses."
        badge={<Badge tone="navy">{filtered.length} students</Badge>}
        actions={
          <Button variant="secondary" size="sm" onClick={loadRoster}>
            <RefreshCw className="h-3.5 w-3.5" />
            Refresh
          </Button>
        }
      />

      <Card className="p-4">
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
          <select
            className="ec-input"
            value={courseId}
            onChange={(e) => {
              setCourseId(e.target.value);
              setSearchParams(e.target.value ? { courseId: e.target.value } : {});
            }}
          >
            {courses.length === 0 && <option value="">No assigned courses</option>}
            {courses.map((c) => (
              <option key={c.courseId} value={c.courseId}>{c.courseCode} — {c.courseName}</option>
            ))}
          </select>
          <div className="relative">
            <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
            <input
              className="ec-input pl-9"
              placeholder="Filter by student name or reg. no…"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
            />
          </div>
        </div>
      </Card>

      {error ? (
        <ErrorState message={error} onRetry={loadRoster} />
      ) : (
        <Card>
          <DataTable
            columns={columns}
            rows={filtered}
            loading={loading}
            emptyIcon={GraduationCap}
            emptyTitle="No enrolled students found"
          />
        </Card>
      )}
    </div>
  );
}
