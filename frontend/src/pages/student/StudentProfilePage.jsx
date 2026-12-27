import React, { useCallback, useEffect, useState } from 'react';
import { KeyRound, Save, Upload, Download, Trash2, FileText } from 'lucide-react';
import { studentService } from '../../services/academicService';
import { documentService } from '../../services/operationsService';
import { PageHeader } from '../../components/ui/PageHeader';
import { Card, CardContent, CardHeader } from '../../components/ui/Card';
import { Badge } from '../../components/ui/Badge';
import { Button } from '../../components/ui/Button';
import { FormField } from '../../components/ui/FormField';
import { DashboardSkeleton } from '../../components/ui/Skeleton';
import { ErrorState } from '../../components/ui/States';
import { ChangePasswordModal } from '../../components/ChangePasswordModal';
import { useToast } from '../../context/ToastContext';
import { extractApiError } from '../../utils/format';
import { formatBytes, formatDate, triggerBlobDownload } from '../../utils/download';

export function StudentProfilePage() {
  const [profile, setProfile] = useState(null);
  const [form, setForm] = useState({ phone: '', address: '', guardianName: '', guardianPhone: '' });
  const [docs, setDocs] = useState([]);
  const [docType, setDocType] = useState('ID_PROOF');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [uploading, setUploading] = useState(false);
  const [error, setError] = useState('');
  const [passwordOpen, setPasswordOpen] = useState(false);
  const toast = useToast();

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [me, myDocs] = await Promise.all([studentService.getMe(), documentService.listMine()]);
      setProfile(me);
      setForm({
        phone: me.phone || '',
        address: me.address || '',
        guardianName: me.guardianName || '',
        guardianPhone: me.guardianPhone || '',
      });
      setDocs(Array.isArray(myDocs) ? myDocs : []);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load profile.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  async function handleSaveProfile(event) {
    event.preventDefault();
    setSaving(true);
    try {
      const updated = await studentService.updateMe({
        phone: form.phone.trim() || null,
        address: form.address.trim() || null,
        guardianName: form.guardianName.trim() || null,
        guardianPhone: form.guardianPhone.trim() || null,
      });
      setProfile(updated);
      toast.success('Contact details updated.');
    } catch (err) {
      toast.error(extractApiError(err, 'Could not update profile.'));
    } finally {
      setSaving(false);
    }
  }

  async function handleUpload(event) {
    const file = event.target.files?.[0];
    if (!file) return;
    setUploading(true);
    try {
      await documentService.upload(file, docType, profile?.id);
      toast.success(`Uploaded ${file.name}.`);
      const myDocs = await documentService.listMine();
      setDocs(Array.isArray(myDocs) ? myDocs : []);
    } catch (err) {
      toast.error(extractApiError(err, 'Upload failed. Check file type and size (max 5 MB).'));
    } finally {
      setUploading(false);
      event.target.value = '';
    }
  }

  async function handleDownload(doc) {
    try {
      const res = await documentService.download(doc.id);
      triggerBlobDownload(res, doc.originalFilename);
    } catch (err) {
      toast.error(extractApiError(err, 'Could not download document.'));
    }
  }

  async function handleDeleteDoc(id) {
    try {
      await documentService.remove(id);
      setDocs((prev) => prev.filter((d) => d.id !== id));
      toast.success('Document deleted.');
    } catch (err) {
      toast.error(extractApiError(err, 'Could not delete document.'));
    }
  }

  if (loading) return <DashboardSkeleton />;
  if (error || !profile) return <ErrorState message={error} onRetry={load} />;

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="My Profile & Documents"
        subtitle={`${profile.registrationNumber} · ${profile.departmentName} · Semester ${profile.semester}`}
        badge={<Badge tone="emerald">{profile.status}</Badge>}
        actions={
          <Button variant="secondary" size="sm" onClick={() => setPasswordOpen(true)}>
            <KeyRound className="h-3.5 w-3.5" />
            Change Password
          </Button>
        }
      />

      <div className="grid grid-cols-1 gap-5 lg:grid-cols-2">
        <Card>
          <CardHeader title="Contact Details" subtitle="Allowed self-service fields (academic info is admin-managed)" />
          <CardContent>
            <form onSubmit={handleSaveProfile} className="space-y-4">
              <div className="grid grid-cols-2 gap-3 rounded-xl bg-slate-50 p-3 text-xs dark:bg-navy-950/60">
                <div>
                  <span className="text-slate-500">Full Name</span>
                  <p className="font-semibold text-navy-900 dark:text-white">{profile.fullName}</p>
                </div>
                <div>
                  <span className="text-slate-500">Email</span>
                  <p className="truncate font-mono text-navy-900 dark:text-white">{profile.email}</p>
                </div>
              </div>
              <FormField label="Phone" htmlFor="sp-phone">
                <input id="sp-phone" className="ec-input" value={form.phone} onChange={(e) => setForm((f) => ({ ...f, phone: e.target.value }))} />
              </FormField>
              <FormField label="Address" htmlFor="sp-addr">
                <input id="sp-addr" className="ec-input" value={form.address} onChange={(e) => setForm((f) => ({ ...f, address: e.target.value }))} />
              </FormField>
              <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                <FormField label="Guardian Name" htmlFor="sp-gname">
                  <input id="sp-gname" className="ec-input" value={form.guardianName} onChange={(e) => setForm((f) => ({ ...f, guardianName: e.target.value }))} />
                </FormField>
                <FormField label="Guardian Phone" htmlFor="sp-gphone">
                  <input id="sp-gphone" className="ec-input" value={form.guardianPhone} onChange={(e) => setForm((f) => ({ ...f, guardianPhone: e.target.value }))} />
                </FormField>
              </div>
              <Button type="submit" loading={saving}>
                <Save className="h-4 w-4" />
                Save Contact Info
              </Button>
            </form>
          </CardContent>
        </Card>

        <Card>
          <CardHeader title="My Documents" subtitle="Upload PDF, PNG, JPG, WEBP, TXT, or DOC/DOCX (max 5 MB)" />
          <CardContent className="space-y-4">
            <div className="flex flex-wrap items-center gap-2.5">
              <select className="ec-input w-44 py-2" value={docType} onChange={(e) => setDocType(e.target.value)}>
                <option value="ID_PROOF">ID Proof</option>
                <option value="PROFILE_PICTURE">Profile Picture</option>
                <option value="TRANSCRIPT">Transcript</option>
                <option value="ASSIGNMENT_FILE">Assignment</option>
                <option value="OTHER">Other</option>
              </select>
              <label className="inline-flex cursor-pointer items-center gap-2 rounded-xl bg-brand-600 px-4 py-2 text-xs font-medium text-white transition hover:bg-brand-700">
                <Upload className="h-4 w-4" />
                {uploading ? 'Uploading…' : 'Upload File'}
                <input type="file" className="hidden" disabled={uploading} onChange={handleUpload} accept=".pdf,.png,.jpg,.jpeg,.webp,.txt,.doc,.docx" />
              </label>
            </div>

            {docs.length === 0 ? (
              <p className="rounded-xl border border-dashed border-slate-300 p-6 text-center text-xs text-slate-500 dark:border-slate-700">
                No documents uploaded yet.
              </p>
            ) : (
              <ul className="divide-y divide-slate-100 rounded-xl border border-slate-200/80 dark:divide-slate-800 dark:border-slate-800">
                {docs.map((doc) => (
                  <li key={doc.id} className="flex items-center justify-between gap-3 px-4 py-3 text-xs">
                    <div className="flex min-w-0 items-center gap-2.5">
                      <FileText className="h-4 w-4 shrink-0 text-brand-500" />
                      <div className="min-w-0">
                        <p className="truncate font-medium text-navy-900 dark:text-slate-100">{doc.originalFilename}</p>
                        <p className="text-[10px] text-slate-500">
                          {doc.documentType} · {formatBytes(doc.fileSizeBytes)} · {formatDate(doc.createdAt)}
                        </p>
                      </div>
                    </div>
                    <div className="flex shrink-0 items-center gap-1">
                      <Button variant="ghost" size="sm" onClick={() => handleDownload(doc)} title="Download">
                        <Download className="h-3.5 w-3.5" />
                      </Button>
                      <Button variant="ghost" size="sm" className="text-rose-600 hover:bg-rose-50 dark:text-rose-400" onClick={() => handleDeleteDoc(doc.id)} title="Delete">
                        <Trash2 className="h-3.5 w-3.5" />
                      </Button>
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </CardContent>
        </Card>
      </div>

      <ChangePasswordModal open={passwordOpen} onClose={() => setPasswordOpen(false)} />
    </div>
  );
}
