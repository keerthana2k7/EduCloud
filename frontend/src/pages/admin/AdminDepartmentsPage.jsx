import React, { useCallback, useEffect, useState } from 'react';
import { Building2, Plus, Pencil, PowerOff, RefreshCw } from 'lucide-react';
import { departmentService } from '../../services/academicService';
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

const EMPTY_FORM = { code: '', name: '', description: '' };

export function AdminDepartmentsPage() {
  const [departments, setDepartments] = useState([]);
  const [activeOnly, setActiveOnly] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [formError, setFormError] = useState('');
  const [saving, setSaving] = useState(false);

  const [deactivating, setDeactivating] = useState(null);
  const [deactivateLoading, setDeactivateLoading] = useState(false);

  const toast = useToast();

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await departmentService.list(activeOnly);
      setDepartments(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load departments.'));
    } finally {
      setLoading(false);
    }
  }, [activeOnly]);

  useEffect(() => {
    load();
  }, [load]);

  function openCreate() {
    setEditing(null);
    setForm(EMPTY_FORM);
    setFormError('');
    setModalOpen(true);
  }

  function openEdit(dept) {
    setEditing(dept);
    setForm({
      code: dept.code || '',
      name: dept.name || '',
      description: dept.description || '',
    });
    setFormError('');
    setModalOpen(true);
  }

  async function handleSave(event) {
    event.preventDefault();
    setFormError('');
    if (!form.code.trim() || !form.name.trim()) {
      setFormError('Department code and name are required.');
      return;
    }
    setSaving(true);
    try {
      const payload = {
        code: form.code.trim().toUpperCase(),
        name: form.name.trim(),
        description: form.description.trim() || null,
      };
      if (editing) {
        await departmentService.update(editing.id, payload);
        toast.success(`Updated ${payload.name}.`);
      } else {
        await departmentService.create(payload);
        toast.success(`Created department ${payload.code}.`);
      }
      setModalOpen(false);
      load();
    } catch (err) {
      setFormError(extractApiError(err, 'Could not save department.'));
    } finally {
      setSaving(false);
    }
  }

  async function handleDeactivate() {
    if (!deactivating) return;
    setDeactivateLoading(true);
    try {
      await departmentService.deactivate(deactivating.id);
      toast.success(`Deactivated ${deactivating.code}.`);
      setDeactivating(null);
      load();
    } catch (err) {
      toast.error(extractApiError(err, 'Failed to deactivate department.'));
    } finally {
      setDeactivateLoading(false);
    }
  }

  const columns = [
    {
      key: 'code',
      header: 'Code',
      render: (row) => (
        <span className="font-mono font-semibold text-brand-600 dark:text-brand-400">
          {row.code}
        </span>
      ),
    },
    {
      key: 'name',
      header: 'Department Name',
      render: (row) => (
        <div>
          <p className="font-medium text-navy-900 dark:text-slate-100">{row.name}</p>
          {row.description && (
            <p className="mt-0.5 line-clamp-1 text-[11px] text-slate-500 dark:text-slate-400">
              {row.description}
            </p>
          )}
        </div>
      ),
    },
    {
      key: 'active',
      header: 'Status',
      render: (row) => (
        <Badge tone={row.active ? 'emerald' : 'slate'}>
          {row.active ? 'Active' : 'Inactive'}
        </Badge>
      ),
    },
    {
      key: 'updatedAt',
      header: 'Updated',
      render: (row) => <span className="text-slate-500 dark:text-slate-400">{formatDate(row.updatedAt)}</span>,
    },
    {
      key: 'actions',
      header: 'Actions',
      align: 'right',
      render: (row) => (
        <div className="inline-flex items-center gap-1.5">
          <Button variant="ghost" size="sm" onClick={() => openEdit(row)} title="Edit">
            <Pencil className="h-3.5 w-3.5" />
            Edit
          </Button>
          {row.active && (
            <Button
              variant="ghost"
              size="sm"
              className="text-rose-600 hover:bg-rose-50 hover:text-rose-700 dark:text-rose-400 dark:hover:bg-rose-950/30"
              onClick={() => setDeactivating(row)}
              title="Deactivate"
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
        title="Departments"
        subtitle="Manage academic departments and organizational codes."
        badge={<Badge tone="navy">{departments.length} total</Badge>}
        actions={
          <>
            <label className="inline-flex cursor-pointer items-center gap-2 rounded-xl border border-slate-200 bg-white px-3 py-2 text-xs font-medium text-slate-700 dark:border-slate-700 dark:bg-surface-darkCard dark:text-slate-300">
              <input
                type="checkbox"
                checked={activeOnly}
                onChange={(e) => setActiveOnly(e.target.checked)}
                className="rounded border-slate-300 text-brand-600 focus:ring-brand-500"
              />
              Active only
            </label>
            <Button variant="secondary" size="sm" onClick={load}>
              <RefreshCw className="h-3.5 w-3.5" />
              Refresh
            </Button>
            <Button size="sm" onClick={openCreate}>
              <Plus className="h-4 w-4" />
              New Department
            </Button>
          </>
        }
      />

      {error ? (
        <ErrorState message={error} onRetry={load} />
      ) : (
        <Card>
          <DataTable
            columns={columns}
            rows={departments}
            loading={loading}
            emptyIcon={Building2}
            emptyTitle="No departments found"
            emptyDescription="Create your first academic department to organize students, faculty, and courses."
          />
        </Card>
      )}

      <Modal
        open={modalOpen}
        onClose={() => !saving && setModalOpen(false)}
        title={editing ? 'Edit Department' : 'Create Department'}
        subtitle="Department codes are normalized to uppercase."
        footer={
          <>
            <Button variant="secondary" onClick={() => setModalOpen(false)} disabled={saving}>
              Cancel
            </Button>
            <Button type="submit" form="dept-form" loading={saving}>
              {editing ? 'Save Changes' : 'Create Department'}
            </Button>
          </>
        }
      >
        <form id="dept-form" onSubmit={handleSave} className="space-y-4">
          {formError && (
            <div className="rounded-xl border border-rose-200 bg-rose-50 px-3.5 py-2.5 text-xs text-rose-700 dark:border-rose-500/30 dark:bg-rose-950/30 dark:text-rose-300">
              {formError}
            </div>
          )}
          <FormField label="Department Code" htmlFor="dept-code" required hint="e.g., CSE, ECE, MECH">
            <input
              id="dept-code"
              className="ec-input font-mono uppercase"
              value={form.code}
              onChange={(e) => setForm((f) => ({ ...f, code: e.target.value }))}
              placeholder="CSE"
              maxLength={15}
              required
            />
          </FormField>
          <FormField label="Department Name" htmlFor="dept-name" required>
            <input
              id="dept-name"
              className="ec-input"
              value={form.name}
              onChange={(e) => setForm((f) => ({ ...f, name: e.target.value }))}
              placeholder="Computer Science & Engineering"
              maxLength={120}
              required
            />
          </FormField>
          <FormField label="Description" htmlFor="dept-desc">
            <textarea
              id="dept-desc"
              className="ec-input min-h-[84px]"
              value={form.description}
              onChange={(e) => setForm((f) => ({ ...f, description: e.target.value }))}
              placeholder="Brief overview of the department"
              maxLength={300}
            />
          </FormField>
        </form>
      </Modal>

      <ConfirmDialog
        open={Boolean(deactivating)}
        onClose={() => setDeactivating(null)}
        onConfirm={handleDeactivate}
        loading={deactivateLoading}
        title="Deactivate Department"
        message={`Soft-deactivate ${deactivating?.name} (${deactivating?.code})? Existing historical records remain intact.`}
        confirmLabel="Deactivate"
      />
    </div>
  );
}
