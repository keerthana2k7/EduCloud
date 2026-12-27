import React, { useCallback, useEffect, useState } from 'react';
import { Users, Plus, Pencil, PowerOff, Search, BookOpen, Trash2, RefreshCw } from 'lucide-react';
import { courseService, departmentService, facultyService } from '../../services/academicService';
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
import { todayIsoDate } from '../../utils/download';

const STATUS_TONES = { ACTIVE: 'emerald', INACTIVE: 'slate', ON_LEAVE: 'amber' };

export function AdminFacultyPage() {
  const [departments, setDepartments] = useState([]);
  const [courses, setCourses] = useState([]);
  const [pageData, setPageData] = useState({ content: [], page: 0, size: 10, totalElements: 0, totalPages: 0, first: true, last: true });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [filters, setFilters] = useState({ search: '', departmentId: '', status: '', page: 0 });

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState({});
  const [formError, setFormError] = useState('');
  const [saving, setSaving] = useState(false);

  const [deactivating, setDeactivating] = useState(null);
  const [deactivateLoading, setDeactivateLoading] = useState(false);

  // Course assignment modal
  const [assignFaculty, setAssignFaculty] = useState(null);
  const [assignments, setAssignments] = useState([]);
  const [assignLoading, setAssignLoading] = useState(false);
  const [assignForm, setAssignForm] = useState({ courseId: '', academicYear: '2025-2026' });

  const toast = useToast();

  useEffect(() => {
    departmentService.list(false).then((d) => setDepartments(Array.isArray(d) ? d : [])).catch(() => {});
    courseService.search({ size: 100, active: true }).then((res) => setCourses(res?.content || [])).catch(() => {});
  }, []);

  const loadFaculty = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const params = { page: filters.page, size: 10, sortBy: 'fullName', sortDir: 'asc' };
      if (filters.search.trim()) params.search = filters.search.trim();
      if (filters.departmentId) params.departmentId = Number(filters.departmentId);
      if (filters.status) params.status = filters.status;
      setPageData(await facultyService.search(params));
    } catch (err) {
      setError(extractApiError(err, 'Failed to load faculty directory.'));
    } finally {
      setLoading(false);
    }
  }, [filters]);

  useEffect(() => {
    const timer = window.setTimeout(loadFaculty, 220);
    return () => window.clearTimeout(timer);
  }, [loadFaculty]);

  function openCreate() {
    setEditing(null);
    setForm({
      fullName: '',
      email: '',
      initialPassword: '',
      phone: '',
      employeeCode: '',
      departmentId: departments[0]?.id ? String(departments[0].id) : '',
      designation: 'Assistant Professor',
      qualification: '',
      joiningDate: todayIsoDate(),
    });
    setFormError('');
    setModalOpen(true);
  }

  function openEdit(member) {
    setEditing(member);
    setForm({
      fullName: member.fullName || '',
      phone: member.phone || '',
      departmentId: String(member.departmentId || ''),
      designation: member.designation || '',
      qualification: member.qualification || '',
      status: member.status || 'ACTIVE',
    });
    setFormError('');
    setModalOpen(true);
  }

  async function handleSave(event) {
    event.preventDefault();
    setFormError('');
    setSaving(true);
    try {
      if (editing) {
        await facultyService.update(editing.id, {
          fullName: form.fullName.trim(),
          phone: form.phone.trim() || null,
          departmentId: Number(form.departmentId),
          designation: form.designation.trim(),
          qualification: form.qualification.trim() || null,
          status: form.status,
        });
        toast.success(`Updated ${form.fullName}.`);
      } else {
        await facultyService.create({
          fullName: form.fullName.trim(),
          email: form.email.trim(),
          initialPassword: form.initialPassword,
          phone: form.phone.trim() || null,
          employeeCode: form.employeeCode.trim().toUpperCase(),
          departmentId: Number(form.departmentId),
          designation: form.designation.trim(),
          qualification: form.qualification.trim() || null,
          joiningDate: form.joiningDate,
        });
        toast.success(`Created faculty profile ${form.employeeCode.toUpperCase()}.`);
      }
      setModalOpen(false);
      loadFaculty();
    } catch (err) {
      setFormError(extractApiError(err, 'Could not save faculty record.'));
    } finally {
      setSaving(false);
    }
  }

  async function handleDeactivate() {
    if (!deactivating) return;
    setDeactivateLoading(true);
    try {
      await facultyService.deactivate(deactivating.id);
      toast.success(`Deactivated ${deactivating.fullName}.`);
      setDeactivating(null);
      loadFaculty();
    } catch (err) {
      toast.error(extractApiError(err, 'Failed to deactivate faculty member.'));
    } finally {
      setDeactivateLoading(false);
    }
  }

  async function openAssignments(member) {
    setAssignFaculty(member);
    setAssignForm({ courseId: courses[0]?.id ? String(courses[0].id) : '', academicYear: '2025-2026' });
    setAssignLoading(true);
    try {
      const list = await facultyService.listCourses(member.id);
      setAssignments(Array.isArray(list) ? list : []);
    } catch (err) {
      toast.error(extractApiError(err, 'Could not load course assignments.'));
      setAssignments([]);
    } finally {
      setAssignLoading(false);
    }
  }

  async function handleAssign(event) {
    event.preventDefault();
    if (!assignFaculty || !assignForm.courseId) return;
    setAssignLoading(true);
    try {
      await facultyService.assignCourse(assignFaculty.id, {
        courseId: Number(assignForm.courseId),
        academicYear: assignForm.academicYear.trim(),
      });
      toast.success('Course assigned successfully.');
      const list = await facultyService.listCourses(assignFaculty.id);
      setAssignments(Array.isArray(list) ? list : []);
    } catch (err) {
      toast.error(extractApiError(err, 'Could not assign course.'));
    } finally {
      setAssignLoading(false);
    }
  }

  async function handleUnassign(assignmentId) {
    if (!assignFaculty) return;
    setAssignLoading(true);
    try {
      await facultyService.unassignCourse(assignFaculty.id, assignmentId);
      toast.success('Course assignment removed.');
      setAssignments((prev) => prev.filter((a) => a.assignmentId !== assignmentId));
    } catch (err) {
      toast.error(extractApiError(err, 'Failed to remove course assignment.'));
    } finally {
      setAssignLoading(false);
    }
  }

  const columns = [
    {
      key: 'employeeCode',
      header: 'Code',
      render: (r) => <span className="font-mono font-semibold text-brand-600 dark:text-brand-400">{r.employeeCode}</span>,
    },
    {
      key: 'fullName',
      header: 'Faculty Member',
      render: (r) => (
        <div>
          <p className="font-medium text-navy-900 dark:text-slate-100">{r.fullName}</p>
          <p className="text-[11px] text-slate-500 dark:text-slate-400">{r.email}</p>
        </div>
      ),
    },
    {
      key: 'departmentCode',
      header: 'Dept',
      render: (r) => <Badge tone="navy">{r.departmentCode}</Badge>,
    },
    {
      key: 'designation',
      header: 'Designation',
      render: (r) => (
        <div>
          <p className="font-medium">{r.designation}</p>
          {r.qualification && <p className="text-[11px] text-slate-500 dark:text-slate-400">{r.qualification}</p>}
        </div>
      ),
    },
    {
      key: 'status',
      header: 'Status',
      render: (r) => <Badge tone={STATUS_TONES[r.status] || 'slate'}>{r.status}</Badge>,
    },
    {
      key: 'actions',
      header: 'Actions',
      align: 'right',
      render: (r) => (
        <div className="inline-flex items-center gap-1">
          <Button variant="ghost" size="sm" onClick={() => openAssignments(r)}>
            <BookOpen className="h-3.5 w-3.5" />
            Courses
          </Button>
          <Button variant="ghost" size="sm" onClick={() => openEdit(r)}>
            <Pencil className="h-3.5 w-3.5" />
          </Button>
          {r.status === 'ACTIVE' && (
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
        title="Faculty Directory"
        subtitle="Manage faculty profiles, statuses, and course assignments."
        badge={<Badge tone="navy">{pageData.totalElements} faculty</Badge>}
        actions={
          <>
            <Button variant="secondary" size="sm" onClick={loadFaculty}>
              <RefreshCw className="h-3.5 w-3.5" />
              Refresh
            </Button>
            <Button size="sm" onClick={openCreate}>
              <Plus className="h-4 w-4" />
              Add Faculty
            </Button>
          </>
        }
      />

      <Card className="p-4">
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
          <div className="relative">
            <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
            <input
              className="ec-input pl-9"
              placeholder="Search name, email, code…"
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
            value={filters.status}
            onChange={(e) => setFilters((f) => ({ ...f, status: e.target.value, page: 0 }))}
          >
            <option value="">All Statuses</option>
            <option value="ACTIVE">Active</option>
            <option value="ON_LEAVE">On Leave</option>
            <option value="INACTIVE">Inactive</option>
          </select>
        </div>
      </Card>

      {error ? (
        <ErrorState message={error} onRetry={loadFaculty} />
      ) : (
        <Card>
          <DataTable
            columns={columns}
            rows={pageData.content}
            loading={loading}
            emptyIcon={Users}
            emptyTitle="No matching faculty members"
            pageInfo={pageData}
            onPageChange={(page) => setFilters((f) => ({ ...f, page }))}
          />
        </Card>
      )}

      {/* Create / Edit Modal */}
      <Modal
        open={modalOpen}
        onClose={() => !saving && setModalOpen(false)}
        title={editing ? `Edit Faculty · ${editing.employeeCode}` : 'Add Faculty Member'}
        size="lg"
        footer={
          <>
            <Button variant="secondary" onClick={() => setModalOpen(false)} disabled={saving}>
              Cancel
            </Button>
            <Button type="submit" form="faculty-form" loading={saving}>
              {editing ? 'Save Changes' : 'Create Faculty'}
            </Button>
          </>
        }
      >
        <form id="faculty-form" onSubmit={handleSave} className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          {formError && (
            <div className="sm:col-span-2 rounded-xl border border-rose-200 bg-rose-50 px-3.5 py-2.5 text-xs text-rose-700 dark:border-rose-500/30 dark:bg-rose-950/30 dark:text-rose-300">
              {formError}
            </div>
          )}
          <FormField label="Full Name" htmlFor="fac-name" required>
            <input id="fac-name" className="ec-input" required value={form.fullName || ''} onChange={(e) => setForm((f) => ({ ...f, fullName: e.target.value }))} />
          </FormField>
          {!editing && (
            <>
              <FormField label="Email" htmlFor="fac-email" required>
                <input id="fac-email" type="email" className="ec-input" required value={form.email || ''} onChange={(e) => setForm((f) => ({ ...f, email: e.target.value }))} />
              </FormField>
              <FormField label="Initial Password" htmlFor="fac-pass" required>
                <input id="fac-pass" type="password" minLength={8} className="ec-input" required value={form.initialPassword || ''} onChange={(e) => setForm((f) => ({ ...f, initialPassword: e.target.value }))} />
              </FormField>
              <FormField label="Employee Code" htmlFor="fac-code" required>
                <input id="fac-code" className="ec-input font-mono uppercase" required value={form.employeeCode || ''} onChange={(e) => setForm((f) => ({ ...f, employeeCode: e.target.value }))} />
              </FormField>
            </>
          )}
          <FormField label="Department" htmlFor="fac-dept" required>
            <select id="fac-dept" className="ec-input" required value={form.departmentId || ''} onChange={(e) => setForm((f) => ({ ...f, departmentId: e.target.value }))}>
              <option value="">Select department</option>
              {departments.map((d) => (
                <option key={d.id} value={d.id}>{d.code} — {d.name}</option>
              ))}
            </select>
          </FormField>
          <FormField label="Designation" htmlFor="fac-desig" required>
            <input id="fac-desig" className="ec-input" required value={form.designation || ''} onChange={(e) => setForm((f) => ({ ...f, designation: e.target.value }))} />
          </FormField>
          <FormField label="Qualification" htmlFor="fac-qual">
            <input id="fac-qual" className="ec-input" value={form.qualification || ''} onChange={(e) => setForm((f) => ({ ...f, qualification: e.target.value }))} placeholder="Ph.D., M.Tech, etc." />
          </FormField>
          <FormField label="Phone" htmlFor="fac-phone">
            <input id="fac-phone" className="ec-input" value={form.phone || ''} onChange={(e) => setForm((f) => ({ ...f, phone: e.target.value }))} />
          </FormField>
          {!editing ? (
            <FormField label="Joining Date" htmlFor="fac-join" required>
              <input id="fac-join" type="date" className="ec-input" required value={form.joiningDate || ''} onChange={(e) => setForm((f) => ({ ...f, joiningDate: e.target.value }))} />
            </FormField>
          ) : (
            <FormField label="Status" htmlFor="fac-status" required>
              <select id="fac-status" className="ec-input" required value={form.status || 'ACTIVE'} onChange={(e) => setForm((f) => ({ ...f, status: e.target.value }))}>
                <option value="ACTIVE">Active</option>
                <option value="ON_LEAVE">On Leave</option>
                <option value="INACTIVE">Inactive</option>
              </select>
            </FormField>
          )}
        </form>
      </Modal>

      {/* Course Assignments Modal */}
      <Modal
        open={Boolean(assignFaculty)}
        onClose={() => setAssignFaculty(null)}
        title={`Course Assignments · ${assignFaculty?.fullName || ''}`}
        subtitle="Assign or unassign active courses for an academic year."
        size="lg"
      >
        <div className="space-y-5">
          <form onSubmit={handleAssign} className="grid grid-cols-1 gap-3 sm:grid-cols-12">
            <div className="sm:col-span-6">
              <select
                className="ec-input"
                required
                value={assignForm.courseId}
                onChange={(e) => setAssignForm((f) => ({ ...f, courseId: e.target.value }))}
              >
                <option value="">Select course to assign</option>
                {courses.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.courseCode} — {c.courseName}
                  </option>
                ))}
              </select>
            </div>
            <div className="sm:col-span-3">
              <input
                className="ec-input font-mono"
                pattern="^\d{4}-\d{4}$"
                placeholder="2025-2026"
                required
                value={assignForm.academicYear}
                onChange={(e) => setAssignForm((f) => ({ ...f, academicYear: e.target.value }))}
              />
            </div>
            <div className="sm:col-span-3">
              <Button type="submit" className="w-full" loading={assignLoading}>
                <Plus className="h-4 w-4" />
                Assign
              </Button>
            </div>
          </form>

          {assignments.length === 0 ? (
            <p className="rounded-xl border border-dashed border-slate-300 p-6 text-center text-xs text-slate-500 dark:border-slate-700 dark:text-slate-400">
              No courses currently assigned to this faculty member.
            </p>
          ) : (
            <ul className="divide-y divide-slate-100 rounded-xl border border-slate-200/80 dark:divide-slate-800 dark:border-slate-800">
              {assignments.map((a) => (
                <li key={a.assignmentId} className="flex items-center justify-between gap-3 px-4 py-3 text-xs">
                  <div>
                    <span className="font-mono font-semibold text-brand-600 dark:text-brand-400">
                      {a.courseCode}
                    </span>{' '}
                    <span className="font-medium text-navy-900 dark:text-slate-100">{a.courseName}</span>
                    <p className="mt-0.5 text-[11px] text-slate-500 dark:text-slate-400">
                      Sem {a.semester} · {a.credits} credits · {a.academicYear}
                    </p>
                  </div>
                  <Button
                    variant="ghost"
                    size="sm"
                    className="text-rose-600 hover:bg-rose-50 dark:text-rose-400"
                    onClick={() => handleUnassign(a.assignmentId)}
                    disabled={assignLoading}
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </Button>
                </li>
              ))}
            </ul>
          )}
        </div>
      </Modal>

      <ConfirmDialog
        open={Boolean(deactivating)}
        onClose={() => setDeactivating(null)}
        onConfirm={handleDeactivate}
        loading={deactivateLoading}
        title="Deactivate Faculty Member"
        message={`Soft-deactivate ${deactivating?.fullName} (${deactivating?.employeeCode})? Login access will be revoked.`}
        confirmLabel="Deactivate"
      />
    </div>
  );
}
