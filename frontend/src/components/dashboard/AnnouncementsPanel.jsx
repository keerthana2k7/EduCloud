import React from 'react';
import { Megaphone } from 'lucide-react';
import { Card, CardContent, CardHeader } from '../ui/Card';
import { Badge } from '../ui/Badge';
import { EmptyState } from '../ui/States';
import { formatRelativeDate } from '../../utils/format';

function priorityTone(priority) {
  switch (priority) {
    case 'URGENT':
    case 'HIGH':
      return 'rose';
    case 'NORMAL':
    case 'MEDIUM':
      return 'brand';
    default:
      return 'slate';
  }
}

export function AnnouncementsPanel({ announcements = [], loading = false, error = '' }) {
  return (
    <Card className="flex h-full flex-col">
      <CardHeader
        title="Recent Announcements"
        subtitle="Role, department, and course notices visible to you"
        action={
          <Badge tone="navy">
            <Megaphone className="h-3 w-3" />
            {announcements.length}
          </Badge>
        }
      />
      <CardContent className="flex-1">
        {loading ? (
          <div className="space-y-3">
            {[1, 2, 3].map((i) => (
              <div key={i} className="ec-skeleton h-20 w-full rounded-xl" />
            ))}
          </div>
        ) : error ? (
          <p className="rounded-xl bg-rose-50 p-3 text-xs text-rose-700 dark:bg-rose-950/30 dark:text-rose-300">
            {error}
          </p>
        ) : announcements.length === 0 ? (
          <EmptyState
            icon={Megaphone}
            title="No announcements yet"
            description="Institution, department, and course updates will appear here."
          />
        ) : (
          <ul className="space-y-3">
            {announcements.slice(0, 5).map((item) => (
              <li
                key={item.id}
                className="rounded-xl border border-slate-100 bg-slate-50/70 p-3.5 transition hover:border-slate-200 dark:border-slate-800/80 dark:bg-navy-950/50 dark:hover:border-slate-700"
              >
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <Badge tone={priorityTone(item.priority)}>
                    {item.priority || 'INFO'}
                  </Badge>
                  <span className="text-[11px] text-slate-400">
                    {formatRelativeDate(item.publishedAt)}
                  </span>
                </div>
                <h4 className="mt-2 text-xs font-semibold text-navy-900 dark:text-slate-100">
                  {item.title}
                </h4>
                <p className="mt-1 line-clamp-2 text-[11px] leading-relaxed text-slate-600 dark:text-slate-400">
                  {item.content}
                </p>
                <div className="mt-2 flex flex-wrap items-center gap-2 text-[10px] font-medium text-slate-500 dark:text-slate-400">
                  <span>By {item.createdByName || 'EduCloud'}</span>
                  {item.courseCode && (
                    <span className="rounded bg-slate-200/70 px-1.5 py-0.5 font-mono dark:bg-slate-800">
                      {item.courseCode}
                    </span>
                  )}
                  {item.departmentCode && !item.courseCode && (
                    <span className="rounded bg-slate-200/70 px-1.5 py-0.5 font-mono dark:bg-slate-800">
                      {item.departmentCode}
                    </span>
                  )}
                </div>
              </li>
            ))}
          </ul>
        )}
      </CardContent>
    </Card>
  );
}
