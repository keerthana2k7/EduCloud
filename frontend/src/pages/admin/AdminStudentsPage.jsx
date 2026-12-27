import React, { useCallback, useEffect, useState } from 'react';
import { GraduationCap, Plus, Pencil, PowerOff, Search, RefreshCw } from 'lucide-react';
import { departmentService, studentService } from '../../services/academicService';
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

const STATUS_TONES = {
  ACTIVE: 'emerald',
  INACTIVE: 'slate',
  GRADUATED: 'brand',
  SUSPENDED: 'rose',
};

const EMPTY_CREATE = {
  fullName: '',
  email: '',
  initialPassword: '',
  phone: '',
  registrationNumber: '',
  departmentId: '',
  semester: 1,
  academicYear: '2025-2026',
  enrollmentDate: todayIsoDate(),
  dateOfBirth: '',
  address: '',
  guardianName: '',
  guardianPhone: '',
};

export function AdminStudentsPage() {
  const [departments, setDepartments] = useState([]);
  const [pageData, setPageData] = useState({ content: [], page: 0, size: 10, totalElements: 0, totalPages: 0, first: true, last: true });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [filters, setFilters] = useState({
    search: '',
    departmentId: '',
    semester: '',
    status: '',
    page: 0,
  });

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState(EMPTY_CREATE);
  const [formError, setFormError] = useState('');
  const [saving, setSaving] = useState(false);
  const [deactivating, setDeactivating] = useState(null);
  const [deactivateLoading, setDeactivateLoading] = useState(false);

  const toast = useToast();

  useEffect(() => {
    departmentService.list(false).then((list) => setDepartments(Array.isArray(list) ? list : [])).catch(() => {});
  }, []);

  const loadStudents = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const params = { page: filters.page, size: 10, sortBy: 'fullName', sortDir: 'asc' };
      if (filters.search.trim()) params.search = filters.search.trim();
      if (filters.departmentId) params.departmentId = Number(filters.departmentId);
      if (filters.semester) params.semester = Number(filters.semester);
      if (filters.status) params.status = filters.status;
      const res = await studentService.search(params);
      setPageData(res);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load students.'));
    } finally {
      setLoading(false);
    }
  }, [filters]);

  useEffect(() => {
    const timer = window.setTimeout(loadStudents, 220);
    return () => window.clearTimeout(timer);
  }, [loadStudents]);

  function openCreate() {
    setEditing(null);
    setForm({
      ...EMPTY_CREATE,
      departmentId: departments[0]?.id ? String(departments[0].id) : '',
      enrollmentDate: todayIsoDate(),
    });
    setFormError('');
    setModalOpen(true);
  }

  function openEdit(student) {
    setEditing(student);
    setForm({
      fullName: student.fullName || '',
      phone: student.phone || '',
      departmentId: String(student.departmentId || ''),
      semester: student.semester || 1,
      academicYear: student.academicYear || '2025-2026',
      dateOfBirth: student.dateOfBirth || '',
      address: student.address || '',
      guardianName: student.guardianName || '',
      guardianPhone: student.guardianPhone || '',
      status: student.status || 'ACTIVE',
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
        await studentService.update(editing.id, {
          fullName: form.fullName.trim(),
          phone: form.phone.trim() || null,
          departmentId: Number(form.departmentId),
          semester: Number(form.semester),
          academicYear: form.academicYear.trim(),
          dateOfBirth: form.dateOfBirth || null,
          address: form.address.trim() || null,
          guardianName: form.guardianName.trim() || null,
          guardianPhone: form.guardianPhone.trim() || null,
          status: form.status,
        });
        toast.success(`Updated student ${form.fullName}.`);
      } else {
        await studentService.create({
          fullName: form.fullName.trim(),
          email: form.email.trim(),
          initialPassword: form.initialPassword,
          phone: form.phone.trim() || null,
          registrationNumber: form.registrationNumber.trim().toUpperCase(),
          departmentId: Number(form.departmentId),
          semester: Number(form.semester),
          academicYear: form.academicYear.trim(),
          enrollmentDate: form.enrollmentDate,
          dateOfBirth: form.dateOfBirth || null,
          address: form.address.trim() || null,
          guardianName: form.guardianName.trim() || null,
          guardianPhone: form.guardianPhone.trim() || null,
        });
        toast.success(`Created student ${form.registrationNumber.toUpperCase()}.`);
      }
      setModalOpen(false);
      loadStudents();
    } catch (err) {
      setFormError(extractApiError(err, 'Could not save student record.'));
    } finally {
      setSaving(false);
    }
  }

  async function handleDeactivate() {
    if (!deactivating) return;
    setDeactivateLoading(true);
    try {
      await studentService.deactivate(deactivating.id);
      toast.success(`Deactivated ${deactivating.fullName}.`);
      setDeactivating(null);
      loadStudents();
    } catch (err) {
      toast.error(extractApiError(err, 'Failed to deactivate student.'));
    } finally {
      setDeactivateLoading(false);
    }
  }

  const columns = [
    {
      key: 'registrationNumber',
      header: 'Reg. No',
      render: (r) => <span className="font-mono font-semibold text-brand-600 dark:text-brand-400">{r.registrationNumber}</span>,
    },
    {
      key: 'fullName',
      header: 'Student',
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
      key: 'semester',
      header: 'Sem / Year',
      render: (r) => (
        <div>
          <span className="font-medium">Sem {r.semester}</span>
          <p className="text-[11px] text-slate-500 dark:text-slate-400">{r.academicYear}</p>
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
        <div className="inline-flex items-center gap-1.5">
          <Button variant="ghost" size="sm" onClick={() => openEdit(r)}>
            <Pencil className="h-3.5 w-3.5" />
            Edit
          </Button>
          {r.status === 'ACTIVE' && (
            <Button
              variant="ghost"
              size="sm"
              className="text-rose-600 hover:bg-rose-50 dark:text-rose-400 dark:hover:bg-rose-950/30"
              onClick={() => setDeactivating(r)}
              title="Deactivate student"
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
        title="Student Directory"
        subtitle="Search, filter, create, edit, and soft-deactivate student accounts."
        badge={<Badge tone="navy">{pageData.totalElements} students</Badge>}
        actions={
          <>
            <Button variant="secondary" size="sm" onClick={loadStudents}>
              <RefreshCw className="h-3.5 w-3.5" />
              Refresh
            </Button>
            <Button size="sm" onClick={openCreate}>
              <Plus className="h-4 w-4" />
              Add Student
            </Button>
          </>
        }
      />

      {/* Filter Bar */}
      <Card className="p-4">
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
          <div className="relative">
            <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
            <input
              className="ec-input pl-9"
              placeholder="Search name, email, reg no…"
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
              <option key={d.id} value={d.id}>
                {d.code} — {d.name}
              </option>
            ))}
          </select>
          <select
            className="ec-input"
            value={filters.semester}
            onChange={(e) => setFilters((f) => ({ ...f, semester: e.target.value, page: 0 }))}
          >
            <option value="">All Semesters</option>
            {[1, 2, 3, 4, 5, 6, 7, 8].map((sem) => (
              <option key={sem} value={sem}>
                Semester {sem}
              </option>
            ))}
          </select>
          <select
            className="ec-input"
            value={filters.status}
            onChange={(e) => setFilters((f) => ({ ...f, status: e.target.value, page: 0 }))}
          >
            <option value="">All Statuses</option>
            <option value="ACTIVE">Active</option>
            <option value="INACTIVE">Inactive</option>
            <option value="GRADUATED">Graduated</option>
            <option value="SUSPENDED">Suspended</option>
          </select>
        </div>
      </Card>

      {error ? (
        <ErrorState message={error} onRetry={loadStudents} />
      ) : (
        <Card>
          <DataTable
            columns={columns}
            rows={pageData.content}
            loading={loading}
            emptyIcon={GraduationCap}
            emptyTitle="No matching students"
            pageInfo={pageData}
            onPageChange={(page) => setFilters((f) => ({ ...f, page }))}
          />
        </Card>
      )}

      {/* Create / Edit Modal */}
      <Modal
        open={modalOpen}
        onClose={() => !saving && setModalOpen(false)}
        title={editing ? `Edit Student · ${editing.registrationNumber}` : 'Add New Student'}
        subtitle={editing ? 'Update profile details and academic standing.' : 'Creates both a login account and student profile.'}
        size="lg"
        footer={
          <>
            <Button variant="secondary" onClick={() => setModalOpen(false)} disabled={saving}>
              Cancel
            </Button>
            <Button type="submit" form="student-form" loading={saving}>
              {editing ? 'Save Changes' : 'Create Student'}
            </Button>
          </>
        }
      >
        <form id="student-form" onSubmit={handleSave} className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          {formError && (
            <div className="sm:col-span-2 rounded-xl border border-rose-200 bg-rose-50 px-3.5 py-2.5 text-xs text-rose-700 dark:border-rose-500/30 dark:bg-rose-950/30 dark:text-rose-300">
              {formError}
            </div>
          )}
          <FormField label="Full Name" htmlFor="st-name" required>
            <input id="st-name" className="ec-input" required value={form.fullName} onChange={(e) => setForm((f) => ({ ...f, fullName: e.target.value }))} />
          </FormField>
          {!editing && (
            <>
              <FormField label="Email" htmlFor="st-email" required>
                <input id="st-email" type="email" className="ec-input" required value={form.email} onChange={(e) => setForm((f) => ({ ...f, email: e.target.value }))} />
              </FormField>
              <FormField label="Initial Password" htmlFor="st-pass" required hint="Minimum 8 characters">
                <input id="st-pass" type="password" className="ec-input" required minLength={8} value={form.initialPassword} onChange={(e) => setForm((f) => ({ ...f, initialPassword: e.target.value }))} />
              </FormField>
              <FormField label="Registration Number" htmlFor="st-reg" required>
                <input id="st-reg" className="ec-input font-mono uppercase" required value={form.registrationNumber} onChange={(e) => setForm((f) => ({ ...f, registrationNumber: e.target.value }))} />
              </FormField>
            </>
          )}
          <FormField label="Department" htmlFor="st-dept" required>
            <select id="st-dept" className="ec-input" required value={form.departmentId} onChange={(e) => setForm((f) => ({ ...f, departmentId: e.target.value }))}>
              <option value="">Select department</option>
              {departments.map((d) => (
                <option key={d.id} value={d.id}>{d.code} — {d.name}</option>
              ))}
            </select>
          </FormField>
          <FormField label="Semester" htmlFor="st-sem" required>
            <input id="st-sem" type="number" min={1} max={8} className="ec-input" required value={form.semester} onChange={(e) => setForm((f) => ({ ...f, semester: e.target.value }))} />
          </FormField>
          <FormField label="Academic Year" htmlFor="st-ay" required hint="YYYY-YYYY format">
            <input id="st-ay" className="ec-input font-mono" pattern="^\d{4}-\d{4}$" required value={form.academicYear} onChange={(e) => setForm((f) => ({ ...f, academicYear: e.target.value }))} />
          </FormField>
          {!editing && (
            <FormField label="Enrollment Date" htmlFor="st-enr" required>
              <input id="st-enr" type="date" className="ec-input" required value={form.enrollmentDate} onChange={(e) => setForm((f) => ({ ...f, enrollmentDate: e.target.value }))} />
            </FormField>
          )}
          {editing && (
            <FormField label="Status" htmlFor="st-status" required>
              <select id="st-status" className="ec-input" required value={form.status} onChange={(e) => setForm((f) => ({ ...f, status: e.target.value }))}>
                <option value="ACTIVE">Active</option>
                <option value="INACTIVE">Inactive</option>
                <option value="GRADUATED">Graduated</option>
                <option value="SUSPENDED">Suspended</option>
              </select>
            </FormField>
          )}
          <FormField label="Phone" htmlFor="st-phone">
            <input id="st-phone" className="ec-input" value={form.phone} onChange={(e) => setForm((f) => ({ ...f, phone: e.target.value }))} />
          </FormField>
          <FormField label="Date of Birth" htmlFor="st-dob">
            <input id="st-dob" type="date" className="ec-input" value={form.dateOfBirth} onChange={(e) => setForm((f) => ({ ...f, dateOfBirth: e.target.value }))} />
          </FormField>
          <FormField label="Guardian Name" htmlFor="st-gname">
            <input id="st-gname" className="ec-input" value={form.guardianName} onChange={(e) => setForm((f) => ({ ...f, guardianName: e.target.value }))} />
          </FormField>
          <FormField label="Guardian Phone" htmlFor="st-gphone">
            <input id="st-gphone" className="ec-input" value={form.guardianPhone} onChange={(e) => setForm((f) => ({ ...f, guardianPhone: e.target.value }))} />
          </FormField>
          <FormField label="Address" htmlFor="st-addr" className="sm:col-span-2">
            <input id="st-addr" className="ec-input" value={form.address} onChange={(e) => setForm((f) => ({ ...f, address: e.target.value }))} />
          </FormField>
        </form>
      </Modal>

      <ConfirmDialog
        open={Boolean(deactivating)}
        onClose={() => setDeactivating(null)}
        onConfirm={handleDeactivate}
        loading={deactivateLoading}
        title="Deactivate Student"
        message={`Soft-deactivate ${deactivating?.fullName} (${deactivating?.registrationNumber})? Login access will be disabled and active refresh tokens revoked.`}
        confirmLabel="Deactivate"
      />
    </div>
  );
}
