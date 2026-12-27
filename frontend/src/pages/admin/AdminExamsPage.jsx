import React, { useCallback, useEffect, useState } from 'react';
import { Award, Plus, Pencil, Trash2, Download, RefreshCw } from 'lucide-react';
import { courseService } from '../../services/academicService';
import { examinationService, markService, reportService } from '../../services/operationsService';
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
import { extractApiError, formatPercent } from '../../utils/format';
import { formatDate, todayIsoDate, triggerBlobDownload } from '../../utils/download';

export function AdminExamsPage() {
  const [courses, setCourses] = useState([]);
  const [courseFilter, setCourseFilter] = useState('');
  const [exams, setExams] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState({});
  const [formError, setFormError] = useState('');
  const [saving, setSaving] = useState(false);

  const [deleting, setDeleting] = useState(null);
  const [deletingBusy, setDeletingBusy] = useState(false);

  const [marksExam, setMarksExam] = useState(null);
  const [marksList, setMarksList] = useState([]);
  const [marksLoading, setMarksLoading] = useState(false);

  const toast = useToast();

  useEffect(() => {
    courseService.search({ size: 100, active: true }).then((res) => setCourses(res?.content || [])).catch(() => {});
  }, []);

  const loadExams = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await examinationService.list(courseFilter ? Number(courseFilter) : undefined);
      setExams(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load examinations.'));
    } finally {
      setLoading(false);
    }
  }, [courseFilter]);

  useEffect(() => {
    loadExams();
  }, [loadExams]);

  function openCreate() {
    setEditing(null);
    setForm({
      courseId: courseFilter || (courses[0]?.id ? String(courses[0].id) : ''),
      title: '',
      examType: 'MIDTERM',
      academicYear: '2025-2026',
      examDate: todayIsoDate(),
      maxMarks: 100,
      passingMarks: 40,
      weightagePercent: 30,
    });
    setFormError('');
    setModalOpen(true);
  }

  function openEdit(exam) {
    setEditing(exam);
    setForm({
      courseId: String(exam.courseId),
      title: exam.title,
      examType: exam.examType,
      academicYear: exam.academicYear,
      examDate: exam.examDate,
      maxMarks: exam.maxMarks,
      passingMarks: exam.passingMarks,
      weightagePercent: exam.weightagePercent ?? '',
    });
    setFormError('');
    setModalOpen(true);
  }

  async function handleSave(event) {
    event.preventDefault();
    setFormError('');
    setSaving(true);
    try {
      const payload = {
        courseId: Number(form.courseId),
        title: form.title.trim(),
        examType: form.examType,
        academicYear: form.academicYear.trim(),
        examDate: form.examDate,
        maxMarks: Number(form.maxMarks),
        passingMarks: Number(form.passingMarks),
        weightagePercent: form.weightagePercent === '' ? null : Number(form.weightagePercent),
      };
      if (editing) {
        await examinationService.update(editing.id, payload);
        toast.success('Examination updated.');
      } else {
        await examinationService.create(payload);
        toast.success('Examination scheduled.');
      }
      setModalOpen(false);
      loadExams();
    } catch (err) {
      setFormError(extractApiError(err, 'Could not save examination.'));
    } finally {
      setSaving(false);
    }
  }

  async function handleDelete() {
    if (!deleting) return;
    setDeletingBusy(true);
    try {
      await examinationService.remove(deleting.id);
      toast.success('Examination deleted.');
      setDeleting(null);
      loadExams();
    } catch (err) {
      toast.error(extractApiError(err, 'Could not delete examination.'));
    } finally {
      setDeletingBusy(false);
    }
  }

  async function openMarks(exam) {
    setMarksExam(exam);
    setMarksLoading(true);
    try {
      const data = await markService.listByExamination(exam.id);
      setMarksList(Array.isArray(data) ? data : []);
    } catch (err) {
      toast.error(extractApiError(err, 'Could not load examination marks.'));
      setMarksList([]);
    } finally {
      setMarksLoading(false);
    }
  }

  async function exportMarks(exam) {
    try {
      const res = await reportService.downloadMarksCsv(exam.id);
      triggerBlobDownload(res, `educloud-marks-exam-${exam.id}.csv`);
      toast.success('Marks CSV downloaded.');
    } catch (err) {
      toast.error(extractApiError(err, 'Failed to export marks CSV.'));
    }
  }

  const columns = [
    {
      key: 'title',
      header: 'Examination',
      render: (r) => (
        <div>
          <p className="font-medium text-navy-900 dark:text-slate-100">{r.title}</p>
          <p className="text-[11px] text-slate-500">
            <span className="font-mono font-semibold text-brand-600 dark:text-brand-400">{r.courseCode}</span> · {r.courseName}
          </p>
        </div>
      ),
    },
    { key: 'examType', header: 'Type', render: (r) => <Badge tone="navy">{r.examType}</Badge> },
    { key: 'examDate', header: 'Date', render: (r) => formatDate(r.examDate) },
    {
      key: 'marks',
      header: 'Max / Pass',
      align: 'center',
      render: (r) => <span className="font-mono">{r.maxMarks} / {r.passingMarks}</span>,
    },
    {
      key: 'actions',
      header: 'Actions',
      align: 'right',
      render: (r) => (
        <div className="inline-flex items-center gap-1">
          <Button variant="ghost" size="sm" onClick={() => openMarks(r)}>
            <Award className="h-3.5 w-3.5" />
            Marks
          </Button>
          <Button variant="ghost" size="sm" onClick={() => exportMarks(r)} title="Export CSV">
            <Download className="h-3.5 w-3.5" />
          </Button>
          <Button variant="ghost" size="sm" onClick={() => openEdit(r)} title="Edit">
            <Pencil className="h-3.5 w-3.5" />
          </Button>
          <Button
            variant="ghost"
            size="sm"
            className="text-rose-600 hover:bg-rose-50 dark:text-rose-400"
            onClick={() => setDeleting(r)}
            title="Delete"
          >
            <Trash2 className="h-3.5 w-3.5" />
          </Button>
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="Examinations & Marks"
        subtitle="Schedule exams, inspect server-graded CBCS results, and export marksheets."
        badge={<Badge tone="navy">{exams.length} exams</Badge>}
        actions={
          <>
            <select
              className="ec-input w-56 py-1.5"
              value={courseFilter}
              onChange={(e) => setCourseFilter(e.target.value)}
            >
              <option value="">All Courses</option>
              {courses.map((c) => (
                <option key={c.id} value={c.id}>{c.courseCode} — {c.courseName}</option>
              ))}
            </select>
            <Button variant="secondary" size="sm" onClick={loadExams}>
              <RefreshCw className="h-3.5 w-3.5" />
            </Button>
            <Button size="sm" onClick={openCreate}>
              <Plus className="h-4 w-4" />
              Schedule Exam
            </Button>
          </>
        }
      />

      {error ? (
        <ErrorState message={error} onRetry={loadExams} />
      ) : (
        <Card>
          <DataTable
            columns={columns}
            rows={exams}
            loading={loading}
            emptyIcon={Award}
            emptyTitle="No examinations scheduled"
          />
        </Card>
      )}

      <Modal
        open={modalOpen}
        onClose={() => !saving && setModalOpen(false)}
        title={editing ? 'Edit Examination' : 'Schedule Examination'}
        size="lg"
        footer={
          <>
            <Button variant="secondary" onClick={() => setModalOpen(false)} disabled={saving}>Cancel</Button>
            <Button type="submit" form="exam-form" loading={saving}>{editing ? 'Save Changes' : 'Schedule'}</Button>
          </>
        }
      >
        <form id="exam-form" onSubmit={handleSave} className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          {formError && (
            <div className="sm:col-span-2 rounded-xl border border-rose-200 bg-rose-50 px-3.5 py-2.5 text-xs text-rose-700 dark:border-rose-500/30 dark:bg-rose-950/30 dark:text-rose-300">
              {formError}
            </div>
          )}
          <FormField label="Course" htmlFor="ex-course" required>
            <select id="ex-course" className="ec-input" required value={form.courseId || ''} onChange={(e) => setForm((f) => ({ ...f, courseId: e.target.value }))}>
              <option value="">Select course</option>
              {courses.map((c) => <option key={c.id} value={c.id}>{c.courseCode} — {c.courseName}</option>)}
            </select>
          </FormField>
          <FormField label="Title" htmlFor="ex-title" required>
            <input id="ex-title" className="ec-input" required value={form.title || ''} onChange={(e) => setForm((f) => ({ ...f, title: e.target.value }))} placeholder="Midterm Exam" />
          </FormField>
          <FormField label="Exam Type" htmlFor="ex-type" required>
            <select id="ex-type" className="ec-input" required value={form.examType || 'MIDTERM'} onChange={(e) => setForm((f) => ({ ...f, examType: e.target.value }))}>
              <option value="INTERNAL">INTERNAL</option>
              <option value="ASSIGNMENT">ASSIGNMENT</option>
              <option value="MIDTERM">MIDTERM</option>
              <option value="SEMESTER">SEMESTER</option>
            </select>
          </FormField>
          <FormField label="Exam Date" htmlFor="ex-date" required>
            <input id="ex-date" type="date" className="ec-input" required value={form.examDate || ''} onChange={(e) => setForm((f) => ({ ...f, examDate: e.target.value }))} />
          </FormField>
          <FormField label="Academic Year" htmlFor="ex-ay" required>
            <input id="ex-ay" className="ec-input font-mono" pattern="^\d{4}-\d{4}$" required value={form.academicYear || ''} onChange={(e) => setForm((f) => ({ ...f, academicYear: e.target.value }))} />
          </FormField>
          <FormField label="Weightage %" htmlFor="ex-wt">
            <input id="ex-wt" type="number" step="0.5" min="0" max="100" className="ec-input" value={form.weightagePercent ?? ''} onChange={(e) => setForm((f) => ({ ...f, weightagePercent: e.target.value }))} />
          </FormField>
          <FormField label="Max Marks" htmlFor="ex-max" required>
            <input id="ex-max" type="number" step="0.5" min="1" className="ec-input" required value={form.maxMarks ?? 100} onChange={(e) => setForm((f) => ({ ...f, maxMarks: e.target.value }))} />
          </FormField>
          <FormField label="Passing Marks" htmlFor="ex-pass" required>
            <input id="ex-pass" type="number" step="0.5" min="0" className="ec-input" required value={form.passingMarks ?? 40} onChange={(e) => setForm((f) => ({ ...f, passingMarks: e.target.value }))} />
          </FormField>
        </form>
      </Modal>

      <Modal
        open={Boolean(marksExam)}
        onClose={() => setMarksExam(null)}
        title={`Marks · ${marksExam?.title || ''}`}
        subtitle={`${marksExam?.courseCode || ''} · Max ${marksExam?.maxMarks || 0} marks`}
        size="xl"
      >
        <DataTable
          loading={marksLoading}
          rows={marksList}
          emptyTitle="No marks entered yet"
          emptyDescription="Faculty can record marks from the Enter Marks workspace."
          columns={[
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
              key: 'score',
              header: 'Score',
              align: 'center',
              render: (r) => <span className="font-mono font-semibold">{r.marksObtained} / {r.maxMarks}</span>,
            },
            { key: 'pct', header: '%', align: 'center', render: (r) => formatPercent(r.percentage) },
            {
              key: 'grade',
              header: 'Grade',
              align: 'center',
              render: (r) => <Badge tone={r.passed ? 'emerald' : 'rose'}>{r.gradeLetter} ({r.gradePoint})</Badge>,
            },
          ]}
        />
      </Modal>

      <ConfirmDialog
        open={Boolean(deleting)}
        onClose={() => setDeleting(null)}
        onConfirm={handleDelete}
        loading={deletingBusy}
        title="Delete Examination"
        message={`Delete "${deleting?.title}" for ${deleting?.courseCode}?`}
        confirmLabel="Delete"
      />
    </div>
  );
}
