import React, { useCallback, useEffect, useState } from 'react';
import { Megaphone, Plus, Trash2, RefreshCw } from 'lucide-react';
import { announcementService } from '../../services/announcementService';
import { courseService, departmentService } from '../../services/academicService';
import { facultyService } from '../../services/academicService';
import { PageHeader } from '../../components/ui/PageHeader';
import { Card } from '../../components/ui/Card';
import { Button } from '../../components/ui/Button';
import { Badge } from '../../components/ui/Badge';
import { Modal } from '../../components/ui/Modal';
import { FormField } from '../../components/ui/FormField';
import { ConfirmDialog } from '../../components/ui/ConfirmDialog';
import { EmptyState, ErrorState } from '../../components/ui/States';
import { Skeleton } from '../../components/ui/Skeleton';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { extractApiError, formatRelativeDate, ROLES } from '../../utils/format';

function priorityTone(priority) {
  if (priority === 'URGENT' || priority === 'HIGH') return 'rose';
  if (priority === 'NORMAL') return 'brand';
  return 'slate';
}

export function AnnouncementsManagerPage() {
  const { user, primaryRole } = useAuth();
  const isAdmin = primaryRole === ROLES.ADMIN;
  const isFaculty = primaryRole === ROLES.FACULTY;
  const canPublish = isAdmin || isFaculty;

  const [announcements, setAnnouncements] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [courses, setCourses] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [modalOpen, setModalOpen] = useState(false);
  const [form, setForm] = useState({
    title: '',
    content: '',
    scope: isFaculty ? 'COURSE' : 'INSTITUTION',
    priority: 'NORMAL',
    departmentId: '',
    courseId: '',
  });
  const [formError, setFormError] = useState('');
  const [saving, setSaving] = useState(false);

  const [deleting, setDeleting] = useState(null);
  const [deletingBusy, setDeletingBusy] = useState(false);

  const toast = useToast();

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await announcementService.listVisible();
      setAnnouncements(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load announcements.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
    if (isAdmin) {
      departmentService.list(true).then((d) => setDepartments(Array.isArray(d) ? d : [])).catch(() => {});
      courseService.search({ size: 100, active: true }).then((r) => setCourses(r?.content || [])).catch(() => {});
    } else if (isFaculty) {
      facultyService.getMyCourses().then((list) => {
        const mapped = (Array.isArray(list) ? list : []).map((a) => ({
          id: a.courseId,
          courseCode: a.courseCode,
          courseName: a.courseName,
        }));
        setCourses(mapped);
      }).catch(() => {});
    }
  }, [load, isAdmin, isFaculty]);

  function openCreate() {
    setForm({
      title: '',
      content: '',
      scope: isFaculty ? 'COURSE' : 'INSTITUTION',
      priority: 'NORMAL',
      departmentId: departments[0]?.id ? String(departments[0].id) : '',
      courseId: courses[0]?.id ? String(courses[0].id) : '',
    });
    setFormError('');
    setModalOpen(true);
  }

  async function handlePublish(event) {
    event.preventDefault();
    setFormError('');
    setSaving(true);
    try {
      const payload = {
        title: form.title.trim(),
        content: form.content.trim(),
        scope: form.scope,
        priority: form.priority,
        departmentId: form.scope === 'DEPARTMENT' && form.departmentId ? Number(form.departmentId) : null,
        courseId: form.scope === 'COURSE' && form.courseId ? Number(form.courseId) : null,
      };
      await announcementService.create(payload);
      toast.success('Announcement published.');
      setModalOpen(false);
      load();
    } catch (err) {
      setFormError(extractApiError(err, 'Could not publish announcement.'));
    } finally {
      setSaving(false);
    }
  }

  async function handleDeactivate() {
    if (!deleting) return;
    setDeletingBusy(true);
    try {
      await announcementService.deactivate(deleting.id);
      toast.success('Announcement removed.');
      setDeleting(null);
      load();
    } catch (err) {
      toast.error(extractApiError(err, 'Could not remove announcement.'));
    } finally {
      setDeletingBusy(false);
    }
  }

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="Announcements"
        subtitle={
          isAdmin
            ? 'Publish institution, department, or course-level notices.'
            : isFaculty
            ? 'Share updates with students enrolled in your assigned courses.'
            : 'Institution, department, and course updates visible to your account.'
        }
        badge={<Badge tone="navy">{announcements.length} active</Badge>}
        actions={
          <>
            <Button variant="secondary" size="sm" onClick={load}>
              <RefreshCw className="h-3.5 w-3.5" />
              Refresh
            </Button>
            {canPublish && (
              <Button size="sm" onClick={openCreate}>
                <Plus className="h-4 w-4" />
                Publish
              </Button>
            )}
          </>
        }
      />

      {loading ? (
        <div className="space-y-3">
          {[1, 2, 3].map((i) => <Skeleton key={i} className="h-28 w-full rounded-2xl" />)}
        </div>
      ) : error ? (
        <ErrorState message={error} onRetry={load} />
      ) : announcements.length === 0 ? (
        <EmptyState
          icon={Megaphone}
          title="No active announcements"
          description={canPublish ? 'Publish an announcement to notify your audience.' : 'New updates will appear here.'}
        />
      ) : (
        <div className="grid grid-cols-1 gap-4">
          {announcements.map((item) => {
            const canDelete = isAdmin || (isFaculty && item.createdByUserId === user?.id);
            return (
              <Card key={item.id} className="p-5">
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div className="flex flex-wrap items-center gap-2">
                    <Badge tone={priorityTone(item.priority)}>{item.priority}</Badge>
                    <Badge tone="navy">{item.scope}</Badge>
                    {item.departmentCode && <Badge tone="slate">{item.departmentCode}</Badge>}
                    {item.courseCode && <Badge tone="brand">{item.courseCode}</Badge>}
                  </div>
                  <div className="flex items-center gap-2">
                    <span className="text-[11px] text-slate-400">{formatRelativeDate(item.publishedAt)}</span>
                    {canDelete && (
                      <Button
                        variant="ghost"
                        size="sm"
                        className="text-rose-600 hover:bg-rose-50 dark:text-rose-400"
                        onClick={() => setDeleting(item)}
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </Button>
                    )}
                  </div>
                </div>
                <h3 className="mt-3 text-base font-semibold text-navy-900 dark:text-white">{item.title}</h3>
                <p className="mt-1.5 whitespace-pre-line text-sm leading-relaxed text-slate-600 dark:text-slate-300">
                  {item.content}
                </p>
                <p className="mt-3 text-[11px] text-slate-500 dark:text-slate-400">
                  Posted by <strong className="text-navy-900 dark:text-slate-200">{item.createdByName || 'EduCloud'}</strong>
                </p>
              </Card>
            );
          })}
        </div>
      )}

      <Modal
        open={modalOpen}
        onClose={() => !saving && setModalOpen(false)}
        title="Publish Announcement"
        size="lg"
        footer={
          <>
            <Button variant="secondary" onClick={() => setModalOpen(false)} disabled={saving}>Cancel</Button>
            <Button type="submit" form="ann-form" loading={saving}>Publish</Button>
          </>
        }
      >
        <form id="ann-form" onSubmit={handlePublish} className="space-y-4">
          {formError && (
            <div className="rounded-xl border border-rose-200 bg-rose-50 px-3.5 py-2.5 text-xs text-rose-700 dark:border-rose-500/30 dark:bg-rose-950/30 dark:text-rose-300">
              {formError}
            </div>
          )}
          <FormField label="Title" htmlFor="ann-title" required>
            <input id="ann-title" className="ec-input" required maxLength={180} value={form.title} onChange={(e) => setForm((f) => ({ ...f, title: e.target.value }))} />
          </FormField>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <FormField label="Scope" htmlFor="ann-scope" required>
              <select
                id="ann-scope"
                className="ec-input"
                value={form.scope}
                disabled={isFaculty}
                onChange={(e) => setForm((f) => ({ ...f, scope: e.target.value }))}
              >
                {isAdmin && <option value="INSTITUTION">INSTITUTION</option>}
                {isAdmin && <option value="DEPARTMENT">DEPARTMENT</option>}
                <option value="COURSE">COURSE</option>
              </select>
            </FormField>
            <FormField label="Priority" htmlFor="ann-prio" required>
              <select id="ann-prio" className="ec-input" value={form.priority} onChange={(e) => setForm((f) => ({ ...f, priority: e.target.value }))}>
                <option value="LOW">LOW</option>
                <option value="NORMAL">NORMAL</option>
                <option value="HIGH">HIGH</option>
                <option value="URGENT">URGENT</option>
              </select>
            </FormField>
          </div>
          {form.scope === 'DEPARTMENT' && isAdmin && (
            <FormField label="Target Department" htmlFor="ann-dept" required>
              <select id="ann-dept" className="ec-input" required value={form.departmentId} onChange={(e) => setForm((f) => ({ ...f, departmentId: e.target.value }))}>
                <option value="">Select department</option>
                {departments.map((d) => <option key={d.id} value={d.id}>{d.code} — {d.name}</option>)}
              </select>
            </FormField>
          )}
          {form.scope === 'COURSE' && (
            <FormField label="Target Course" htmlFor="ann-course" required>
              <select id="ann-course" className="ec-input" required value={form.courseId} onChange={(e) => setForm((f) => ({ ...f, courseId: e.target.value }))}>
                <option value="">Select course</option>
                {courses.map((c) => <option key={c.id} value={c.id}>{c.courseCode} — {c.courseName}</option>)}
              </select>
            </FormField>
          )}
          <FormField label="Content" htmlFor="ann-body" required>
            <textarea id="ann-body" className="ec-input min-h-[120px]" required maxLength={5000} value={form.content} onChange={(e) => setForm((f) => ({ ...f, content: e.target.value }))} />
          </FormField>
        </form>
      </Modal>

      <ConfirmDialog
        open={Boolean(deleting)}
        onClose={() => setDeleting(null)}
        onConfirm={handleDeactivate}
        loading={deletingBusy}
        title="Remove Announcement"
        message={`Deactivate "${deleting?.title}" so it is no longer visible?`}
        confirmLabel="Remove"
      />
    </div>
  );
}
