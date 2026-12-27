import React, { useCallback, useEffect, useState } from 'react';
import { BookOpen, Plus, Pencil, PowerOff, Search, RefreshCw } from 'lucide-react';
import { courseService, departmentService } from '../../services/academicService';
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

export function AdminCoursesPage() {
  const [departments, setDepartments] = useState([]);
  const [pageData, setPageData] = useState({ content: [], page: 0, size: 10, totalElements: 0, totalPages: 0, first: true, last: true });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [filters, setFilters] = useState({ search: '', departmentId: '', semester: '', active: '', page: 0 });

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState({});
  const [formError, setFormError] = useState('');
  const [saving, setSaving] = useState(false);
  const [deactivating, setDeactivating] = useState(null);
  const [deactivateLoading, setDeactivateLoading] = useState(false);

  const toast = useToast();

  useEffect(() => {
    departmentService.list(false).then((d) => setDepartments(Array.isArray(d) ? d : [])).catch(() => {});
  }, []);

  const loadCourses = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const params = { page: filters.page, size: 10, sortBy: 'courseCode', sortDir: 'asc' };
      if (filters.search.trim()) params.search = filters.search.trim();
      if (filters.departmentId) params.departmentId = Number(filters.departmentId);
      if (filters.semester) params.semester = Number(filters.semester);
      if (filters.active !== '') params.active = filters.active === 'true';
      setPageData(await courseService.search(params));
    } catch (err) {
      setError(extractApiError(err, 'Failed to load courses.'));
    } finally {
      setLoading(false);
    }
  }, [filters]);

  useEffect(() => {
    const timer = window.setTimeout(loadCourses, 220);
    return () => window.clearTimeout(timer);
  }, [loadCourses]);

  function openCreate() {
    setEditing(null);
    setForm({
      courseCode: '',
      courseName: '',
      description: '',
      credits: 4,
      departmentId: departments[0]?.id ? String(departments[0].id) : '',
      semester: 1,
    });
    setFormError('');
    setModalOpen(true);
  }

  function openEdit(course) {
    setEditing(course);
    setForm({
      courseCode: course.courseCode || '',
      courseName: course.courseName || '',
      description: course.description || '',
      credits: course.credits ?? 4,
      departmentId: String(course.departmentId || ''),
      semester: course.semester || 1,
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
        courseCode: form.courseCode.trim().toUpperCase(),
        courseName: form.courseName.trim(),
        description: form.description.trim() || null,
        credits: Number(form.credits),
        departmentId: Number(form.departmentId),
        semester: Number(form.semester),
      };
      if (editing) {
        await courseService.update(editing.id, payload);
        toast.success(`Updated course ${payload.courseCode}.`);
      } else {
        await courseService.create(payload);
        toast.success(`Created course ${payload.courseCode}.`);
      }
      setModalOpen(false);
      loadCourses();
    } catch (err) {
      setFormError(extractApiError(err, 'Could not save course.'));
    } finally {
      setSaving(false);
    }
  }

  async function handleDeactivate() {
    if (!deactivating) return;
    setDeactivateLoading(true);
    try {
      await courseService.deactivate(deactivating.id);
      toast.success(`Deactivated ${deactivating.courseCode}.`);
      setDeactivating(null);
      loadCourses();
    } catch (err) {
      toast.error(extractApiError(err, 'Failed to deactivate course.'));
    } finally {
      setDeactivateLoading(false);
    }
  }

  const columns = [
    {
      key: 'courseCode',
      header: 'Code',
      render: (r) => <span className="font-mono font-semibold text-brand-600 dark:text-brand-400">{r.courseCode}</span>,
    },
    {
      key: 'courseName',
      header: 'Course',
      render: (r) => (
        <div>
          <p className="font-medium text-navy-900 dark:text-slate-100">{r.courseName}</p>
          {r.assignedFaculty?.length > 0 && (
            <p className="mt-0.5 text-[11px] text-slate-500 dark:text-slate-400">
              Faculty: {r.assignedFaculty.map((f) => f.fullName).join(', ')}
            </p>
          )}
        </div>
      ),
    },
    {
      key: 'departmentCode',
      header: 'Dept / Sem',
      render: (r) => (
        <div className="flex items-center gap-1.5">
          <Badge tone="navy">{r.departmentCode}</Badge>
          <span className="text-slate-500 dark:text-slate-400">S{r.semester}</span>
        </div>
      ),
    },
    {
      key: 'credits',
      header: 'Credits',
      align: 'center',
      render: (r) => <span className="font-mono font-semibold">{r.credits}</span>,
    },
    {
      key: 'enrolledStudentCount',
      header: 'Enrolled',
      align: 'center',
      render: (r) => <Badge tone="brand">{r.enrolledStudentCount}</Badge>,
    },
    {
      key: 'active',
      header: 'Status',
      render: (r) => <Badge tone={r.active ? 'emerald' : 'slate'}>{r.active ? 'Active' : 'Inactive'}</Badge>,
    },
    {
      key: 'actions',
      header: 'Actions',
      align: 'right',
      render: (r) => (
        <div className="inline-flex items-center gap-1">
          <Button variant="ghost" size="sm" onClick={() => openEdit(r)}>
            <Pencil className="h-3.5 w-3.5" />
          </Button>
          {r.active && (
            <Button
              variant="ghost"
              size="sm"
              className="text-rose-600 hover:bg-rose-50 dark:text-rose-400 dark:hover:bg-rose-950/30"
              onClick={() => setDeactivating(r)}
            >
              <PowerOff className="h-3.5 w-3.5" />
            </Button>
          )}
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="Course Catalog"
        subtitle="Create and manage academic courses, credit weights, and status."
        badge={<Badge tone="navy">{pageData.totalElements} courses</Badge>}
        actions={
          <>
            <Button variant="secondary" size="sm" onClick={loadCourses}>
              <RefreshCw className="h-3.5 w-3.5" />
              Refresh
            </Button>
            <Button size="sm" onClick={openCreate}>
              <Plus className="h-4 w-4" />
              New Course
            </Button>
          </>
        }
      />

      <Card className="p-4">
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
          <div className="relative">
            <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
            <input
              className="ec-input pl-9"
              placeholder="Search code or title…"
              value={filters.search}
              onChange={(e) => setFilters((f) => ({ ...f, search: e.target.value, page: 0 }))}
            />
          </div>
          <select
            className="ec-input"
            value={filters.departmentId}
            onChange={(e) => setFilters((f) => ({ ...f, departmentId: e.target.value, page: 0 }))}
          >
            <option value="">All Departments</option>
            {departments.map((d) => (
              <option key={d.id} value={d.id}>{d.code} — {d.name}</option>
            ))}
          </select>
          <select
            className="ec-input"
            value={filters.semester}
            onChange={(e) => setFilters((f) => ({ ...f, semester: e.target.value, page: 0 }))}
          >
            <option value="">All Semesters</option>
            {[1, 2, 3, 4, 5, 6, 7, 8].map((s) => (
              <option key={s} value={s}>Semester {s}</option>
            ))}
          </select>
          <select
            className="ec-input"
            value={filters.active}
            onChange={(e) => setFilters((f) => ({ ...f, active: e.target.value, page: 0 }))}
          >
            <option value="">All Statuses</option>
            <option value="true">Active</option>
            <option value="false">Inactive</option>
          </select>
        </div>
      </Card>

      {error ? (
        <ErrorState message={error} onRetry={loadCourses} />
      ) : (
        <Card>
          <DataTable
            columns={columns}
            rows={pageData.content}
            loading={loading}
            emptyIcon={BookOpen}
            emptyTitle="No courses found"
            pageInfo={pageData}
            onPageChange={(page) => setFilters((f) => ({ ...f, page }))}
          />
        </Card>
      )}

      <Modal
        open={modalOpen}
        onClose={() => !saving && setModalOpen(false)}
        title={editing ? `Edit Course · ${editing.courseCode}` : 'Create Course'}
        size="lg"
        footer={
          <>
            <Button variant="secondary" onClick={() => setModalOpen(false)} disabled={saving}>
              Cancel
            </Button>
            <Button type="submit" form="course-form" loading={saving}>
              {editing ? 'Save Changes' : 'Create Course'}
            </Button>
          </>
        }
      >
        <form id="course-form" onSubmit={handleSave} className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          {formError && (
            <div className="sm:col-span-2 rounded-xl border border-rose-200 bg-rose-50 px-3.5 py-2.5 text-xs text-rose-700 dark:border-rose-500/30 dark:bg-rose-950/30 dark:text-rose-300">
              {formError}
            </div>
          )}
          <FormField label="Course Code" htmlFor="c-code" required>
            <input id="c-code" className="ec-input font-mono uppercase" required value={form.courseCode || ''} onChange={(e) => setForm((f) => ({ ...f, courseCode: e.target.value }))} placeholder="CS301" />
          </FormField>
          <FormField label="Course Name" htmlFor="c-name" required>
            <input id="c-name" className="ec-input" required value={form.courseName || ''} onChange={(e) => setForm((f) => ({ ...f, courseName: e.target.value }))} placeholder="Database Management Systems" />
          </FormField>
          <FormField label="Department" htmlFor="c-dept" required>
            <select id="c-dept" className="ec-input" required value={form.departmentId || ''} onChange={(e) => setForm((f) => ({ ...f, departmentId: e.target.value }))}>
              <option value="">Select department</option>
              {departments.map((d) => (
                <option key={d.id} value={d.id}>{d.code} — {d.name}</option>
              ))}
            </select>
          </FormField>
          <FormField label="Semester" htmlFor="c-sem" required>
            <input id="c-sem" type="number" min={1} max={8} className="ec-input" required value={form.semester || 1} onChange={(e) => setForm((f) => ({ ...f, semester: e.target.value }))} />
          </FormField>
          <FormField label="Credits" htmlFor="c-cred" required>
            <input id="c-cred" type="number" step="0.5" min="0.5" max="10" className="ec-input" required value={form.credits ?? 4} onChange={(e) => setForm((f) => ({ ...f, credits: e.target.value }))} />
          </FormField>
          <FormField label="Description" htmlFor="c-desc" className="sm:col-span-2">
            <textarea id="c-desc" className="ec-input min-h-[84px]" value={form.description || ''} onChange={(e) => setForm((f) => ({ ...f, description: e.target.value }))} />
          </FormField>
        </form>
      </Modal>

      <ConfirmDialog
        open={Boolean(deactivating)}
        onClose={() => setDeactivating(null)}
        onConfirm={handleDeactivate}
        loading={deactivateLoading}
        title="Deactivate Course"
        message={`Soft-deactivate ${deactivating?.courseCode} (${deactivating?.courseName})? Existing enrollments and marks are preserved.`}
        confirmLabel="Deactivate"
      />
    </div>
  );
}
