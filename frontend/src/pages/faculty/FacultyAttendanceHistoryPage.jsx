import React, { useCallback, useEffect, useState } from 'react';
import { ClipboardList, Pencil, RefreshCw } from 'lucide-react';
import { facultyService } from '../../services/academicService';
import { attendanceService } from '../../services/operationsService';
import { PageHeader } from '../../components/ui/PageHeader';
import { Card } from '../../components/ui/Card';
import { Button } from '../../components/ui/Button';
import { Badge } from '../../components/ui/Badge';
import { DataTable } from '../../components/ui/DataTable';
import { Modal } from '../../components/ui/Modal';
import { FormField } from '../../components/ui/FormField';
import { ErrorState } from '../../components/ui/States';
import { useToast } from '../../context/ToastContext';
import { extractApiError } from '../../utils/format';
import { formatDateTime, todayIsoDate } from '../../utils/download';

const STATUS_TONES = { PRESENT: 'emerald', LATE: 'amber', ABSENT: 'rose' };

export function FacultyAttendanceHistoryPage() {
  const [courses, setCourses] = useState([]);
  const [courseId, setCourseId] = useState('');
  const [date, setDate] = useState(todayIsoDate());
  const [records, setRecords] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const [editing, setEditing] = useState(null);
  const [editForm, setEditForm] = useState({ status: 'PRESENT', remarks: '' });
  const [saving, setSaving] = useState(false);
  const toast = useToast();

  useEffect(() => {
    facultyService.getMyCourses().then((list) => {
      const arr = Array.isArray(list) ? list : [];
      setCourses(arr);
      if (arr[0]) setCourseId(String(arr[0].courseId));
    }).catch(() => {});
  }, []);

  const load = useCallback(async () => {
    if (!courseId || !date) return;
    setLoading(true);
    setError('');
    try {
      const data = await attendanceService.listByCourseAndDate(Number(courseId), date);
      setRecords(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load attendance history.'));
    } finally {
      setLoading(false);
    }
  }, [courseId, date]);

  useEffect(() => {
    load();
  }, [load]);

  function openEdit(row) {
    setEditing(row);
    setEditForm({ status: row.status, remarks: row.remarks || '' });
  }

  async function handleSaveEdit(event) {
    event.preventDefault();
    if (!editing) return;
    setSaving(true);
    try {
      await attendanceService.update(editing.id, {
        status: editForm.status,
        remarks: editForm.remarks.trim() || null,
      });
      toast.success('Attendance record updated.');
      setEditing(null);
      load();
    } catch (err) {
      toast.error(extractApiError(err, 'Failed to update attendance record.'));
    } finally {
      setSaving(false);
    }
  }

  const columns = [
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
    { key: 'status', header: 'Status', render: (r) => <Badge tone={STATUS_TONES[r.status] || 'slate'}>{r.status}</Badge> },
    { key: 'remarks', header: 'Remarks', render: (r) => r.remarks || '—' },
    { key: 'updatedAt', header: 'Updated', render: (r) => <span className="text-[11px] text-slate-500">{formatDateTime(r.updatedAt)}</span> },
    {
      key: 'actions',
      header: 'Edit',
      align: 'right',
      render: (r) => (
        <Button variant="ghost" size="sm" onClick={() => openEdit(r)}>
          <Pencil className="h-3.5 w-3.5" />
          Edit
        </Button>
      ),
    },
  ];

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="Attendance History"
        subtitle="Review and correct previously recorded attendance sessions."
        actions={
          <Button variant="secondary" size="sm" onClick={load}>
            <RefreshCw className="h-3.5 w-3.5" />
            Refresh
          </Button>
        }
      />

      <Card className="p-4">
        <div className="flex flex-wrap items-center gap-3">
          <select className="ec-input max-w-md flex-1" value={courseId} onChange={(e) => setCourseId(e.target.value)}>
            {courses.length === 0 && <option value="">No assigned courses</option>}
            {courses.map((c) => <option key={c.courseId} value={c.courseId}>{c.courseCode} — {c.courseName}</option>)}
          </select>
          <input type="date" className="ec-input w-44" value={date} onChange={(e) => setDate(e.target.value)} />
        </div>
      </Card>

      {error ? (
        <ErrorState message={error} onRetry={load} />
      ) : (
        <Card>
          <DataTable
            columns={columns}
            rows={records}
            loading={loading}
            emptyIcon={ClipboardList}
            emptyTitle="No attendance records for this date"
          />
        </Card>
      )}

      <Modal
        open={Boolean(editing)}
        onClose={() => !saving && setEditing(null)}
        title={`Edit Attendance · ${editing?.studentName || ''}`}
        size="sm"
        footer={
          <>
            <Button variant="secondary" onClick={() => setEditing(null)} disabled={saving}>Cancel</Button>
            <Button type="submit" form="att-edit-form" loading={saving}>Update</Button>
          </>
        }
      >
        <form id="att-edit-form" onSubmit={handleSaveEdit} className="space-y-4">
          <FormField label="Status" htmlFor="ae-status" required>
            <select id="ae-status" className="ec-input" value={editForm.status} onChange={(e) => setEditForm((f) => ({ ...f, status: e.target.value }))}>
              <option value="PRESENT">PRESENT</option>
              <option value="LATE">LATE</option>
              <option value="ABSENT">ABSENT</option>
            </select>
          </FormField>
          <FormField label="Remarks" htmlFor="ae-rem">
            <input id="ae-rem" className="ec-input" maxLength={255} value={editForm.remarks} onChange={(e) => setEditForm((f) => ({ ...f, remarks: e.target.value }))} />
          </FormField>
        </form>
      </Modal>
    </div>
  );
}
