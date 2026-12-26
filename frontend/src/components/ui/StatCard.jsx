import React from 'react';
import { cn } from '../../utils/format';

const ICON_TONES = {
  brand: 'bg-brand-50 text-brand-600 dark:bg-brand-500/15 dark:text-brand-300',
  navy: 'bg-navy-50 text-navy-700 dark:bg-slate-800 dark:text-slate-200',
  emerald: 'bg-emerald-50 text-emerald-600 dark:bg-emerald-500/15 dark:text-emerald-300',
  amber: 'bg-amber-50 text-amber-600 dark:bg-amber-500/15 dark:text-amber-300',
  rose: 'bg-rose-50 text-rose-600 dark:bg-rose-500/15 dark:text-rose-300',
};

export function StatCard({ label, value, hint, icon: Icon, tone = 'brand', badge, className }) {
  return (
    <div className={cn('ec-card group p-5 transition duration-200 hover:-translate-y-0.5 hover:shadow-elevated', className)}>
      <div className="flex items-start justify-between gap-4">
        <div className="min-w-0 flex-1">
          <p className="text-xs font-medium uppercase tracking-wider text-slate-500 dark:text-slate-400">
            {label}
          </p>
          <div className="mt-2 flex flex-wrap items-baseline gap-2">
            <span className="text-2xl font-bold tracking-tight text-navy-900 dark:text-white">
              {value}
            </span>
            {badge}
          </div>
          {hint && (
            <p className="mt-1.5 text-xs text-slate-500 dark:text-slate-400">{hint}</p>
          )}
        </div>
        {Icon && (
          <div
            className={cn(
              'flex h-11 w-11 shrink-0 items-center justify-center rounded-xl transition group-hover:scale-105',
              ICON_TONES[tone] || ICON_TONES.brand
            )}
          >
            <Icon className="h-5 w-5" aria-hidden="true" />
          </div>
        )}
      </div>
    </div>
  );
}
