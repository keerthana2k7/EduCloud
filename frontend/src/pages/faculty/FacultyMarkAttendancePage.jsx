import React, { useCallback, useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { CalendarCheck2, CheckCheck, Save, RefreshCw } from 'lucide-react';
import { enrollmentService, facultyService } from '../../services/academicService';
import { attendanceService } from '../../services/operationsService';
import { PageHeader } from '../../components/ui/PageHeader';
import { Card, CardContent, CardHeader } from '../../components/ui/Card';
import { Button } from '../../components/ui/Button';
import { Badge } from '../../components/ui/Badge';
import { EmptyState, ErrorState } from '../../components/ui/States';
import { Skeleton } from '../../components/ui/Skeleton';
import { useToast } from '../../context/ToastContext';
import { extractApiError } from '../../utils/format';
import { todayIsoDate } from '../../utils/download';

const STATUS_OPTIONS = [
  { value: 'PRESENT', label: 'Present', activeClass: 'bg-emerald-600 text-white border-emerald-600' },
  { value: 'LATE', label: 'Late', activeClass: 'bg-amber-500 text-white border-amber-500' },
  { value: 'ABSENT', label: 'Absent', activeClass: 'bg-rose-600 text-white border-rose-600' },
];

export function FacultyMarkAttendancePage() {
  const [searchParams] = useSearchParams();
  const [courses, setCourses] = useState([]);
  const [courseId, setCourseId] = useState(searchParams.get('courseId') || '');
  const [date, setDate] = useState(todayIsoDate());
  const [overwriteExisting, setOverwriteExisting] = useState(false);

  const [students, setStudents] = useState([]);
  const [entries, setEntries] = useState({});
  const [existingCount, setExistingCount] = useState(0);
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  const toast = useToast();

  useEffect(() => {
    facultyService.getMyCourses().then((list) => {
      const arr = Array.isArray(list) ? list : [];
      setCourses(arr);
      if (!courseId && arr[0]) setCourseId(String(arr[0].courseId));
    }).catch(() => {});
  }, [courseId]);

  const loadSession = useCallback(async () => {
    if (!courseId || !date) return;
    setLoading(true);
    setError('');
    try {
      const [roster, existing] = await Promise.all([
        enrollmentService.listByCourse(Number(courseId)),
        attendanceService.listByCourseAndDate(Number(courseId), date),
      ]);
      const rosterList = Array.isArray(roster) ? roster : [];
      const existingList = Array.isArray(existing) ? existing : [];
      const existingMap = new Map(existingList.map((r) => [r.studentId, r]));

      setStudents(rosterList);
      setExistingCount(existingList.length);
      if (existingList.length > 0) setOverwriteExisting(true);

      const initialEntries = {};
      for (const s of rosterList) {
        const prev = existingMap.get(s.studentId);
        initialEntries[s.studentId] = {
          status: prev?.status || 'PRESENT',
          remarks: prev?.remarks || '',
        };
      }
      setEntries(initialEntries);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load course roster.'));
    } finally {
      setLoading(false);
    }
  }, [courseId, date]);

  useEffect(() => {
    loadSession();
  }, [loadSession]);

  function markAll(status) {
    setEntries((prev) => {
      const next = { ...prev };
      for (const s of students) {
        next[s.studentId] = { ...(next[s.studentId] || {}), status };
      }
      return next;
    });
  }

  function updateEntry(studentId, patch) {
    setEntries((prev) => ({
      ...prev,
      [studentId]: { ...(prev[studentId] || { status: 'PRESENT', remarks: '' }), ...patch },
    }));
  }

  async function handleSave() {
    if (!courseId || students.length === 0) return;
    setSaving(true);
    try {
      const records = students.map((s) => ({
        studentId: s.studentId,
        status: entries[s.studentId]?.status || 'PRESENT',
        remarks: entries[s.studentId]?.remarks?.trim() || null,
      }));
      await attendanceService.markBulk({
        courseId: Number(courseId),
        attendanceDate: date,
        records,
        overwriteExisting,
      });
      toast.success(`Saved attendance for ${records.length} student(s) on ${date}.`);
      loadSession();
    } catch (err) {
      toast.error(extractApiError(err, 'Failed to save bulk attendance.'));
    } finally {
      setSaving(false);
    }
  }

  const presentCount = students.filter((s) => entries[s.studentId]?.status === 'PRESENT').length;
  const lateCount = students.filter((s) => entries[s.studentId]?.status === 'LATE').length;
  const absentCount = students.filter((s) => entries[s.studentId]?.status === 'ABSENT').length;

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="Mark Bulk Attendance"
        subtitle="Record Present, Late, or Absent status for an entire course session."
        actions={
          <Button variant="secondary" size="sm" onClick={loadSession}>
            <RefreshCw className="h-3.5 w-3.5" />
            Reload
          </Button>
        }
      />

      <Card className="p-4">
        <div className="grid grid-cols-1 gap-3 md:grid-cols-12 md:items-center">
          <div className="md:col-span-5">
            <select className="ec-input" value={courseId} onChange={(e) => setCourseId(e.target.value)}>
              {courses.length === 0 && <option value="">No assigned courses</option>}
              {courses.map((c) => (
                <option key={c.courseId} value={c.courseId}>{c.courseCode} — {c.courseName}</option>
              ))}
            </select>
          </div>
          <div className="md:col-span-3">
            <input type="date" className="ec-input" value={date} onChange={(e) => setDate(e.target.value)} />
          </div>
          <div className="md:col-span-4 flex flex-wrap items-center justify-end gap-2">
            <Button variant="secondary" size="sm" onClick={() => markAll('PRESENT')} disabled={students.length === 0}>
              <CheckCheck className="h-3.5 w-3.5" />
              All Present
            </Button>
            <Button size="sm" onClick={handleSave} loading={saving} disabled={students.length === 0 || !courseId}>
              <Save className="h-3.5 w-3.5" />
              Save Attendance
            </Button>
          </div>
        </div>
        <div className="mt-3 flex flex-wrap items-center justify-between gap-3 border-t border-slate-100 pt-3 text-xs dark:border-slate-800">
          <div className="flex flex-wrap items-center gap-2">
            <Badge tone="emerald">Present: {presentCount}</Badge>
            <Badge tone="amber">Late: {lateCount}</Badge>
            <Badge tone="rose">Absent: {absentCount}</Badge>
            {existingCount > 0 && (
              <Badge tone="navy">{existingCount} existing record(s) loaded</Badge>
            )}
          </div>
          <label className="inline-flex cursor-pointer items-center gap-2 text-slate-600 dark:text-slate-300">
            <input
              type="checkbox"
              checked={overwriteExisting}
              onChange={(e) => setOverwriteExisting(e.target.checked)}
              className="rounded border-slate-300 text-brand-600 focus:ring-brand-500"
            />
            Overwrite existing records for this date
          </label>
        </div>
      </Card>

      {error ? (
        <ErrorState message={error} onRetry={loadSession} />
      ) : loading ? (
        <div className="space-y-2.5">
          {[1, 2, 3, 4].map((i) => <Skeleton key={i} className="h-14 w-full rounded-xl" />)}
        </div>
      ) : students.length === 0 ? (
        <EmptyState
          icon={CalendarCheck2}
          title="No enrolled students for this course"
          description="Select an assigned course with active student enrollments."
        />
      ) : (
        <Card>
          <CardHeader title="Attendance Sheet" subtitle={`${students.length} enrolled students · ${date}`} />
          <CardContent className="p-0">
            <div className="divide-y divide-slate-100 dark:divide-slate-800/80">
              {students.map((s) => {
                const entry = entries[s.studentId] || { status: 'PRESENT', remarks: '' };
                return (
                  <div
                    key={s.studentId}
                    className="flex flex-col gap-3 px-5 py-3.5 sm:flex-row sm:items-center sm:justify-between"
                  >
                    <div className="min-w-0 flex-1">
                      <p className="font-medium text-sm text-navy-900 dark:text-slate-100">{s.studentName}</p>
                      <p className="font-mono text-[11px] text-slate-500 dark:text-slate-400">{s.registrationNumber}</p>
                    </div>
                    <div className="flex flex-wrap items-center gap-2">
                      <div className="inline-flex rounded-xl border border-slate-200 p-0.5 dark:border-slate-700">
                        {STATUS_OPTIONS.map((opt) => (
                          <button
                            key={opt.value}
                            type="button"
                            onClick={() => updateEntry(s.studentId, { status: opt.value })}
                            className={`rounded-lg px-2.5 py-1 text-xs font-medium transition ${
                              entry.status === opt.value
                                ? opt.activeClass
                                : 'text-slate-600 hover:bg-slate-100 dark:text-slate-300 dark:hover:bg-slate-800'
                            }`}
                          >
                            {opt.label}
                          </button>
                        ))}
                      </div>
                      <input
                        className="ec-input w-44 py-1.5 text-xs"
                        placeholder="Optional remarks"
                        maxLength={255}
                        value={entry.remarks}
                        onChange={(e) => updateEntry(s.studentId, { remarks: e.target.value })}
                      />
                    </div>
                  </div>
                );
              })}
            </div>
          </CardContent>
        </Card>
      )}
    </div>
  );
}
