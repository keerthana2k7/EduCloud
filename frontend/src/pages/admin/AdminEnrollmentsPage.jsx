import React, { useCallback, useEffect, useState } from 'react';
import { ClipboardList, Plus, Trash2, RefreshCw } from 'lucide-react';
import { courseService, enrollmentService, studentService } from '../../services/academicService';
import { PageHeader } from '../../components/ui/PageHeader';
import { Card } from '../../components/ui/Card';
import { Button } from '../../components/ui/Button';
import { Badge } from '../../components/ui/Badge';
import { DataTable } from '../../components/ui/DataTable';
import { Modal } from '../../components/ui/Modal';
import { FormField } from '../../components/ui/FormField';
import { ConfirmDialog } from '../../components/ui/ConfirmDialog';
import { ErrorState } from '../../components/ui/States';
import { useToast } from '../../context/ToastContext';
import { extractApiError } from '../../utils/format';
import { formatDate } from '../../utils/download';

const STATUS_TONES = { ENROLLED: 'emerald', COMPLETED: 'brand', DROPPED: 'rose' };

export function AdminEnrollmentsPage() {
  const [courses, setCourses] = useState([]);
  const [students, setStudents] = useState([]);
  const [mode, setMode] = useState('course');
  const [selectedId, setSelectedId] = useState('');
  const [enrollments, setEnrollments] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const [modalOpen, setModalOpen] = useState(false);
  const [form, setForm] = useState({ studentId: '', courseId: '', academicYear: '2025-2026' });
  const [formError, setFormError] = useState('');
  const [saving, setSaving] = useState(false);

  const [dropping, setDropping] = useState(null);
  const [droppingBusy, setDroppingBusy] = useState(false);

  const toast = useToast();

  useEffect(() => {
    Promise.all([
      courseService.search({ size: 100, active: true }),
      studentService.search({ size: 100, status: 'ACTIVE' }),
    ])
      .then(([courseRes, studentRes]) => {
        const cList = courseRes?.content || [];
        const sList = studentRes?.content || [];
        setCourses(cList);
        setStudents(sList);
        if (cList[0]) setSelectedId(String(cList[0].id));
      })
      .catch(() => {});
  }, []);

  const loadEnrollments = useCallback(async () => {
    if (!selectedId) {
      setEnrollments([]);
      return;
    }
    setLoading(true);
    setError('');
    try {
      const data =
        mode === 'course'
          ? await enrollmentService.listByCourse(Number(selectedId))
          : await enrollmentService.listByStudent(Number(selectedId));
      setEnrollments(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load enrollments.'));
    } finally {
      setLoading(false);
    }
  }, [mode, selectedId]);

  useEffect(() => {
    loadEnrollments();
  }, [loadEnrollments]);

  function switchMode(nextMode) {
    setMode(nextMode);
    if (nextMode === 'course') {
      setSelectedId(courses[0]?.id ? String(courses[0].id) : '');
    } else {
      setSelectedId(students[0]?.id ? String(students[0].id) : '');
    }
  }

  function openEnrollModal() {
    setForm({
      studentId: students[0]?.id ? String(students[0].id) : '',
      courseId: mode === 'course' && selectedId ? selectedId : courses[0]?.id ? String(courses[0].id) : '',
      academicYear: '2025-2026',
    });
    setFormError('');
    setModalOpen(true);
  }

  async function handleEnroll(event) {
    event.preventDefault();
    setFormError('');
    setSaving(true);
    try {
      await enrollmentService.enroll({
        studentId: Number(form.studentId),
        courseId: Number(form.courseId),
        academicYear: form.academicYear.trim(),
      });
      toast.success('Student enrolled successfully.');
      setModalOpen(false);
      loadEnrollments();
    } catch (err) {
      setFormError(extractApiError(err, 'Could not enroll student.'));
    } finally {
      setSaving(false);
    }
  }

  async function handleStatusChange(id, status) {
    try {
      await enrollmentService.updateStatus(id, status);
      toast.success(`Enrollment marked ${status}.`);
      loadEnrollments();
    } catch (err) {
      toast.error(extractApiError(err, 'Could not update enrollment status.'));
    }
  }

  async function handleDrop() {
    if (!dropping) return;
    setDroppingBusy(true);
    try {
      await enrollmentService.drop(dropping.id);
      toast.success('Enrollment dropped.');
      setDropping(null);
      loadEnrollments();
    } catch (err) {
      toast.error(extractApiError(err, 'Could not drop enrollment.'));
    } finally {
      setDroppingBusy(false);
    }
  }

  const columns = [
    {
      key: 'student',
      header: 'Student',
      render: (r) => (
        <div>
          <p className="font-medium text-navy-900 dark:text-slate-100">{r.studentName}</p>
          <p className="font-mono text-[11px] text-slate-500 dark:text-slate-400">{r.registrationNumber}</p>
        </div>
      ),
    },
    {
      key: 'course',
      header: 'Course',
      render: (r) => (
        <div>
          <span className="font-mono font-semibold text-brand-600 dark:text-brand-400">{r.courseCode}</span>{' '}
          <span className="font-medium">{r.courseName}</span>
          <p className="text-[11px] text-slate-500 dark:text-slate-400">
            Sem {r.semester} · {r.credits} cr · {r.departmentCode}
          </p>
        </div>
      ),
    },
    {
      key: 'academicYear',
      header: 'Year / Enrolled',
      render: (r) => (
        <div>
          <span className="font-mono">{r.academicYear}</span>
          <p className="text-[11px] text-slate-500 dark:text-slate-400">{formatDate(r.enrolledOn)}</p>
        </div>
      ),
    },
    {
      key: 'status',
      header: 'Status',
      render: (r) => (
        <select
          value={r.status}
          onChange={(e) => handleStatusChange(r.id, e.target.value)}
          className="rounded-lg border border-slate-200 bg-white px-2 py-1 text-xs font-medium dark:border-slate-700 dark:bg-navy-950"
        >
          <option value="ENROLLED">ENROLLED</option>
          <option value="COMPLETED">COMPLETED</option>
          <option value="DROPPED">DROPPED</option>
        </select>
      ),
    },
    {
      key: 'actions',
      header: 'Actions',
      align: 'right',
      render: (r) =>
        r.status === 'ENROLLED' ? (
          <Button
            variant="ghost"
            size="sm"
            className="text-rose-600 hover:bg-rose-50 dark:text-rose-400"
            onClick={() => setDropping(r)}
            title="Drop enrollment"
          >
            <Trash2 className="h-3.5 w-3.5" />
            Drop
          </Button>
        ) : (
          <Badge tone={STATUS_TONES[r.status] || 'slate'}>{r.status}</Badge>
        ),
    },
  ];

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="Enrollments"
        subtitle="Enroll students into courses with duplicate prevention and status tracking."
        badge={<Badge tone="navy">{enrollments.length} shown</Badge>}
        actions={
          <>
            <Button variant="secondary" size="sm" onClick={loadEnrollments}>
              <RefreshCw className="h-3.5 w-3.5" />
              Refresh
            </Button>
            <Button size="sm" onClick={openEnrollModal}>
              <Plus className="h-4 w-4" />
              Enroll Student
            </Button>
          </>
        }
      />

      <Card className="p-4">
        <div className="flex flex-wrap items-center gap-3">
          <div className="inline-flex rounded-xl border border-slate-200 bg-slate-50 p-1 dark:border-slate-700 dark:bg-navy-950/60">
            <button
              type="button"
              onClick={() => switchMode('course')}
              className={`rounded-lg px-3 py-1.5 text-xs font-medium transition ${
                mode === 'course'
                  ? 'bg-white text-brand-600 shadow-sm dark:bg-surface-darkCard dark:text-brand-300'
                  : 'text-slate-600 dark:text-slate-400'
              }`}
            >
              By Course
            </button>
            <button
              type="button"
              onClick={() => switchMode('student')}
              className={`rounded-lg px-3 py-1.5 text-xs font-medium transition ${
                mode === 'student'
                  ? 'bg-white text-brand-600 shadow-sm dark:bg-surface-darkCard dark:text-brand-300'
                  : 'text-slate-600 dark:text-slate-400'
              }`}
            >
              By Student
            </button>
          </div>
          <select
            className="ec-input max-w-md flex-1"
            value={selectedId}
            onChange={(e) => setSelectedId(e.target.value)}
          >
            {mode === 'course'
              ? courses.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.courseCode} — {c.courseName}
                  </option>
                ))
              : students.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.registrationNumber} — {s.fullName}
                  </option>
                ))}
          </select>
        </div>
      </Card>

      {error ? (
        <ErrorState message={error} onRetry={loadEnrollments} />
      ) : (
        <Card>
          <DataTable
            columns={columns}
            rows={enrollments}
            loading={loading}
            emptyIcon={ClipboardList}
            emptyTitle="No enrollments found"
            emptyDescription="Select another course/student or enroll a student using the button above."
          />
        </Card>
      )}

      <Modal
        open={modalOpen}
        onClose={() => !saving && setModalOpen(false)}
        title="Enroll Student in Course"
        footer={
          <>
            <Button variant="secondary" onClick={() => setModalOpen(false)} disabled={saving}>
              Cancel
            </Button>
            <Button type="submit" form="enroll-form" loading={saving}>
              Enroll
            </Button>
          </>
        }
      >
        <form id="enroll-form" onSubmit={handleEnroll} className="space-y-4">
          {formError && (
            <div className="rounded-xl border border-rose-200 bg-rose-50 px-3.5 py-2.5 text-xs text-rose-700 dark:border-rose-500/30 dark:bg-rose-950/30 dark:text-rose-300">
              {formError}
            </div>
          )}
          <FormField label="Student" htmlFor="en-student" required>
            <select id="en-student" className="ec-input" required value={form.studentId} onChange={(e) => setForm((f) => ({ ...f, studentId: e.target.value }))}>
              <option value="">Select student</option>
              {students.map((s) => (
                <option key={s.id} value={s.id}>{s.registrationNumber} — {s.fullName}</option>
              ))}
            </select>
          </FormField>
          <FormField label="Course" htmlFor="en-course" required>
            <select id="en-course" className="ec-input" required value={form.courseId} onChange={(e) => setForm((f) => ({ ...f, courseId: e.target.value }))}>
              <option value="">Select course</option>
              {courses.map((c) => (
                <option key={c.id} value={c.id}>{c.courseCode} — {c.courseName}</option>
              ))}
            </select>
          </FormField>
          <FormField label="Academic Year" htmlFor="en-ay" required>
            <input id="en-ay" className="ec-input font-mono" pattern="^\d{4}-\d{4}$" required value={form.academicYear} onChange={(e) => setForm((f) => ({ ...f, academicYear: e.target.value }))} />
          </FormField>
        </form>
      </Modal>

      <ConfirmDialog
        open={Boolean(dropping)}
        onClose={() => setDropping(null)}
        onConfirm={handleDrop}
        loading={droppingBusy}
        title="Drop Enrollment"
        message={`Mark ${dropping?.studentName}'s enrollment in ${dropping?.courseCode} as DROPPED?`}
        confirmLabel="Drop Enrollment"
      />
    </div>
  );
}
