import React, { useCallback, useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Award, Plus, Save, Download, RefreshCw } from 'lucide-react';
import { enrollmentService, facultyService } from '../../services/academicService';
import { examinationService, markService, reportService } from '../../services/operationsService';
import { PageHeader } from '../../components/ui/PageHeader';
import { Card, CardContent, CardHeader } from '../../components/ui/Card';
import { Button } from '../../components/ui/Button';
import { Badge } from '../../components/ui/Badge';
import { Modal } from '../../components/ui/Modal';
import { FormField } from '../../components/ui/FormField';
import { EmptyState, ErrorState } from '../../components/ui/States';
import { Skeleton } from '../../components/ui/Skeleton';
import { useToast } from '../../context/ToastContext';
import { extractApiError } from '../../utils/format';
import { todayIsoDate, triggerBlobDownload } from '../../utils/download';

export function FacultyMarksPage() {
  const [searchParams] = useSearchParams();
  const [courses, setCourses] = useState([]);
  const [courseId, setCourseId] = useState(searchParams.get('courseId') || '');
  const [exams, setExams] = useState([]);
  const [examId, setExamId] = useState('');

  const [students, setStudents] = useState([]);
  const [marksMap, setMarksMap] = useState({});
  const [inputs, setInputs] = useState({});
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  const [examModal, setExamModal] = useState(false);
  const [examForm, setExamForm] = useState({
    title: '',
    examType: 'MIDTERM',
    academicYear: '2025-2026',
    examDate: todayIsoDate(),
    maxMarks: 100,
    passingMarks: 40,
    weightagePercent: 30,
  });
  const [examSaving, setExamSaving] = useState(false);

  const toast = useToast();

  useEffect(() => {
    facultyService.getMyCourses().then((list) => {
      const arr = Array.isArray(list) ? list : [];
      setCourses(arr);
      if (!courseId && arr[0]) setCourseId(String(arr[0].courseId));
    }).catch(() => {});
  }, [courseId]);

  const loadExams = useCallback(async () => {
    if (!courseId) {
      setExams([]);
      setExamId('');
      return;
    }
    try {
      const data = await examinationService.list(Number(courseId));
      const arr = Array.isArray(data) ? data : [];
      setExams(arr);
      setExamId((prev) => (arr.some((e) => String(e.id) === prev) ? prev : arr[0] ? String(arr[0].id) : ''));
    } catch {
      setExams([]);
    }
  }, [courseId]);

  useEffect(() => {
    loadExams();
  }, [loadExams]);

  const loadMarksSheet = useCallback(async () => {
    if (!courseId || !examId) {
      setStudents([]);
      setMarksMap({});
      return;
    }
    setLoading(true);
    setError('');
    try {
      const [roster, existingMarks] = await Promise.all([
        enrollmentService.listByCourse(Number(courseId)),
        markService.listByExamination(Number(examId)),
      ]);
      const rosterList = Array.isArray(roster) ? roster : [];
      const marksList = Array.isArray(existingMarks) ? existingMarks : [];
      const mMap = {};
      for (const m of marksList) mMap[m.studentId] = m;

      setStudents(rosterList);
      setMarksMap(mMap);

      const nextInputs = {};
      for (const s of rosterList) {
        const existing = mMap[s.studentId];
        nextInputs[s.studentId] = {
          marksObtained: existing ? String(existing.marksObtained) : '',
          remarks: existing?.remarks || '',
        };
      }
      setInputs(nextInputs);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load marks sheet.'));
    } finally {
      setLoading(false);
    }
  }, [courseId, examId]);

  useEffect(() => {
    loadMarksSheet();
  }, [loadMarksSheet]);

  const selectedExam = exams.find((e) => String(e.id) === examId);

  async function handleSaveMarks() {
    if (!examId) return;
    const entries = students
      .filter((s) => inputs[s.studentId]?.marksObtained !== '' && inputs[s.studentId]?.marksObtained !== undefined)
      .map((s) => ({
        studentId: s.studentId,
        marksObtained: Number(inputs[s.studentId].marksObtained),
        remarks: inputs[s.studentId].remarks?.trim() || null,
      }));

    if (entries.length === 0) {
      toast.warning('Enter marks for at least one student before saving.');
      return;
    }

    setSaving(true);
    try {
      await markService.enterBulk({
        examinationId: Number(examId),
        entries,
        updateExisting: true,
      });
      toast.success(`Saved & graded marks for ${entries.length} student(s).`);
      loadMarksSheet();
    } catch (err) {
      toast.error(extractApiError(err, 'Failed to save marks.'));
    } finally {
      setSaving(false);
    }
  }

  async function handleCreateExam(event) {
    event.preventDefault();
    if (!courseId) return;
    setExamSaving(true);
    try {
      const created = await examinationService.create({
        courseId: Number(courseId),
        title: examForm.title.trim(),
        examType: examForm.examType,
        academicYear: examForm.academicYear.trim(),
        examDate: examForm.examDate,
        maxMarks: Number(examForm.maxMarks),
        passingMarks: Number(examForm.passingMarks),
        weightagePercent: examForm.weightagePercent === '' ? null : Number(examForm.weightagePercent),
      });
      toast.success('Examination created.');
      setExamModal(false);
      await loadExams();
      if (created?.id) setExamId(String(created.id));
    } catch (err) {
      toast.error(extractApiError(err, 'Failed to create examination.'));
    } finally {
      setExamSaving(false);
    }
  }

  async function handleExportCsv() {
    if (!examId) return;
    try {
      triggerBlobDownload(await reportService.downloadMarksCsv(Number(examId)), `educloud-marks-exam-${examId}.csv`);
      toast.success('Marks CSV downloaded.');
    } catch (err) {
      toast.error(extractApiError(err, 'Failed to export marks CSV.'));
    }
  }

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="Enter Exam Marks"
        subtitle="Bulk enter marks — CBCS letter grades and grade points are calculated server-side."
        actions={
          <>
            <Button variant="secondary" size="sm" onClick={() => setExamModal(true)} disabled={!courseId}>
              <Plus className="h-3.5 w-3.5" />
              New Exam
            </Button>
            <Button variant="secondary" size="sm" onClick={handleExportCsv} disabled={!examId}>
              <Download className="h-3.5 w-3.5" />
              Export CSV
            </Button>
            <Button size="sm" onClick={handleSaveMarks} loading={saving} disabled={!examId || students.length === 0}>
              <Save className="h-3.5 w-3.5" />
              Save & Grade
            </Button>
          </>
        }
      />

      <Card className="p-4">
        <div className="grid grid-cols-1 gap-3 md:grid-cols-12 md:items-center">
          <div className="md:col-span-5">
            <select className="ec-input" value={courseId} onChange={(e) => setCourseId(e.target.value)}>
              {courses.length === 0 && <option value="">No assigned courses</option>}
              {courses.map((c) => <option key={c.courseId} value={c.courseId}>{c.courseCode} — {c.courseName}</option>)}
            </select>
          </div>
          <div className="md:col-span-5">
            <select className="ec-input" value={examId} onChange={(e) => setExamId(e.target.value)}>
              {exams.length === 0 && <option value="">No exams scheduled yet</option>}
              {exams.map((ex) => (
                <option key={ex.id} value={ex.id}>{ex.title} ({ex.examType} · Max {ex.maxMarks})</option>
              ))}
            </select>
          </div>
          <div className="md:col-span-2 flex justify-end">
            <Button variant="secondary" size="sm" onClick={loadMarksSheet}>
              <RefreshCw className="h-3.5 w-3.5" />
              Reload
            </Button>
          </div>
        </div>
      </Card>

      {error ? (
        <ErrorState message={error} onRetry={loadMarksSheet} />
      ) : loading ? (
        <div className="space-y-2.5">{[1, 2, 3, 4].map((i) => <Skeleton key={i} className="h-14 w-full rounded-xl" />)}</div>
      ) : !selectedExam ? (
        <EmptyState
          icon={Award}
          title="Select or create an examination"
          description="Schedule an exam for this course to start entering student marks."
        />
      ) : students.length === 0 ? (
        <EmptyState
          icon={Award}
          title="No enrolled students"
          description="Enrollments are required before entering marks."
        />
      ) : (
        <Card>
          <CardHeader
            title={`${selectedExam.title} — ${selectedExam.courseCode}`}
            subtitle={`Max marks: ${selectedExam.maxMarks} · Passing: ${selectedExam.passingMarks}`}
            action={<Badge tone="navy">{Object.keys(marksMap).length} / {students.length} graded</Badge>}
          />
          <CardContent className="p-0">
            <div className="divide-y divide-slate-100 dark:divide-slate-800/80">
              {students.map((s) => {
                const graded = marksMap[s.studentId];
                const input = inputs[s.studentId] || { marksObtained: '', remarks: '' };
                return (
                  <div
                    key={s.studentId}
                    className="flex flex-col gap-3 px-5 py-3.5 md:flex-row md:items-center md:justify-between"
                  >
                    <div className="min-w-0 flex-1">
                      <p className="text-sm font-medium text-navy-900 dark:text-slate-100">{s.studentName}</p>
                      <p className="font-mono text-[11px] text-slate-500">{s.registrationNumber}</p>
                    </div>
                    <div className="flex flex-wrap items-center gap-2.5">
                      <input
                        type="number"
                        step="0.5"
                        min="0"
                        max={selectedExam.maxMarks}
                        placeholder={`0–${selectedExam.maxMarks}`}
                        className="ec-input w-28 py-1.5 font-mono text-xs"
                        value={input.marksObtained}
                        onChange={(e) =>
                          setInputs((prev) => ({
                            ...prev,
                            [s.studentId]: { ...input, marksObtained: e.target.value },
                          }))
                        }
                      />
                      <input
                        placeholder="Remarks (optional)"
                        className="ec-input w-44 py-1.5 text-xs"
                        value={input.remarks}
                        onChange={(e) =>
                          setInputs((prev) => ({
                            ...prev,
                            [s.studentId]: { ...input, remarks: e.target.value },
                          }))
                        }
                      />
                      <div className="w-24 text-right">
                        {graded ? (
                          <Badge tone={graded.passed ? 'emerald' : 'rose'}>
                            {graded.gradeLetter} ({graded.gradePoint})
                          </Badge>
                        ) : (
                          <Badge tone="slate">Pending</Badge>
                        )}
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>
          </CardContent>
        </Card>
      )}

      <Modal
        open={examModal}
        onClose={() => !examSaving && setExamModal(false)}
        title="Create Examination"
        footer={
          <>
            <Button variant="secondary" onClick={() => setExamModal(false)} disabled={examSaving}>Cancel</Button>
            <Button type="submit" form="fac-exam-form" loading={examSaving}>Create</Button>
          </>
        }
      >
        <form id="fac-exam-form" onSubmit={handleCreateExam} className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <FormField label="Title" htmlFor="fe-title" required className="sm:col-span-2">
            <input id="fe-title" className="ec-input" required value={examForm.title} onChange={(e) => setExamForm((f) => ({ ...f, title: e.target.value }))} placeholder="Internal Assessment 1" />
          </FormField>
          <FormField label="Type" htmlFor="fe-type" required>
            <select id="fe-type" className="ec-input" value={examForm.examType} onChange={(e) => setExamForm((f) => ({ ...f, examType: e.target.value }))}>
              <option value="INTERNAL">INTERNAL</option>
              <option value="ASSIGNMENT">ASSIGNMENT</option>
              <option value="MIDTERM">MIDTERM</option>
              <option value="SEMESTER">SEMESTER</option>
            </select>
          </FormField>
          <FormField label="Date" htmlFor="fe-date" required>
            <input id="fe-date" type="date" className="ec-input" required value={examForm.examDate} onChange={(e) => setExamForm((f) => ({ ...f, examDate: e.target.value }))} />
          </FormField>
          <FormField label="Max Marks" htmlFor="fe-max" required>
            <input id="fe-max" type="number" min="1" className="ec-input" required value={examForm.maxMarks} onChange={(e) => setExamForm((f) => ({ ...f, maxMarks: e.target.value }))} />
          </FormField>
          <FormField label="Passing Marks" htmlFor="fe-pass" required>
            <input id="fe-pass" type="number" min="0" className="ec-input" required value={examForm.passingMarks} onChange={(e) => setExamForm((f) => ({ ...f, passingMarks: e.target.value }))} />
          </FormField>
          <FormField label="Academic Year" htmlFor="fe-ay" required>
            <input id="fe-ay" className="ec-input font-mono" pattern="^\d{4}-\d{4}$" required value={examForm.academicYear} onChange={(e) => setExamForm((f) => ({ ...f, academicYear: e.target.value }))} />
          </FormField>
          <FormField label="Weightage %" htmlFor="fe-wt">
            <input id="fe-wt" type="number" min="0" max="100" className="ec-input" value={examForm.weightagePercent} onChange={(e) => setExamForm((f) => ({ ...f, weightagePercent: e.target.value }))} />
          </FormField>
        </form>
      </Modal>
    </div>
  );
}
