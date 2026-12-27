import React, { useCallback, useEffect, useState } from 'react';
import { ShieldCheck, Search, RefreshCw } from 'lucide-react';
import { auditLogService } from '../../services/operationsService';
import { PageHeader } from '../../components/ui/PageHeader';
import { Card } from '../../components/ui/Card';
import { Button } from '../../components/ui/Button';
import { Badge } from '../../components/ui/Badge';
import { DataTable } from '../../components/ui/DataTable';
import { ErrorState } from '../../components/ui/States';
import { extractApiError } from '../../utils/format';
import { formatDateTime } from '../../utils/download';

function actionTone(action = '') {
  if (action.includes('FAIL') || action.includes('REUSE') || action.includes('LIMIT')) return 'rose';
  if (action.includes('DELETE') || action.includes('DEACTIVAT')) return 'amber';
  if (action.includes('SUCCESS') || action.includes('CREATED')) return 'emerald';
  return 'brand';
}

export function AdminAuditLogsPage() {
  const [pageData, setPageData] = useState({ content: [], page: 0, size: 20, totalElements: 0, totalPages: 0, first: true, last: true });
  const [filters, setFilters] = useState({ action: '', entityType: '', page: 0 });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const params = { page: filters.page, size: 20 };
      if (filters.action.trim()) params.action = filters.action.trim();
      if (filters.entityType.trim()) params.entityType = filters.entityType.trim();
      setPageData(await auditLogService.search(params));
    } catch (err) {
      setError(extractApiError(err, 'Failed to load audit logs.'));
    } finally {
      setLoading(false);
    }
  }, [filters]);

  useEffect(() => {
    const timer = window.setTimeout(load, 220);
    return () => window.clearTimeout(timer);
  }, [load]);

  const columns = [
    {
      key: 'createdAt',
      header: 'Timestamp',
      render: (r) => <span className="whitespace-nowrap font-mono text-[11px]">{formatDateTime(r.createdAt)}</span>,
    },
    {
      key: 'action',
      header: 'Action',
      render: (r) => <Badge tone={actionTone(r.action)}>{r.action}</Badge>,
    },
    {
      key: 'actorEmail',
      header: 'Actor',
      render: (r) => r.actorEmail || <span className="text-slate-400">System / Anonymous</span>,
    },
    {
      key: 'entity',
      header: 'Entity',
      render: (r) => (
        <span className="font-mono text-[11px]">
          {r.entityType || '—'}{r.entityId ? ` #${r.entityId}` : ''}
        </span>
      ),
    },
    {
      key: 'ipAddress',
      header: 'IP',
      render: (r) => <span className="font-mono text-[11px] text-slate-500">{r.ipAddress || '—'}</span>,
    },
    {
      key: 'detailsJson',
      header: 'Details',
      render: (r) => (
        <span className="block max-w-[260px] truncate font-mono text-[10px] text-slate-500" title={r.detailsJson || ''}>
          {r.detailsJson || '—'}
        </span>
      ),
    },
  ];

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="Security Audit Logs"
        subtitle="Immutable record of authentication, RBAC, and academic mutations."
        badge={<Badge tone="navy">{pageData.totalElements} events</Badge>}
        actions={
          <Button variant="secondary" size="sm" onClick={load}>
            <RefreshCw className="h-3.5 w-3.5" />
            Refresh
          </Button>
        }
      />

      <Card className="p-4">
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
          <div className="relative">
            <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
            <input
              className="ec-input pl-9"
              placeholder="Filter by action (e.g. LOGIN_SUCCESS, STUDENT_CREATED)"
              value={filters.action}
              onChange={(e) => setFilters((f) => ({ ...f, action: e.target.value, page: 0 }))}
            />
          </div>
          <input
            className="ec-input"
            placeholder="Filter by entity type (e.g. AUTH, STUDENT, DOCUMENT)"
            value={filters.entityType}
            onChange={(e) => setFilters((f) => ({ ...f, entityType: e.target.value, page: 0 }))}
          />
        </div>
      </Card>

      {error ? (
        <ErrorState message={error} onRetry={load} />
      ) : (
        <Card>
          <DataTable
            columns={columns}
            rows={pageData.content}
            loading={loading}
            emptyIcon={ShieldCheck}
            emptyTitle="No matching audit events"
            pageInfo={pageData}
            onPageChange={(page) => setFilters((f) => ({ ...f, page }))}
          />
        </Card>
      )}
    </div>
  );
}
