import React from 'react';
import { cn } from '../../utils/format';

export function FormField({ label, htmlFor, required = false, hint, error, className, children }) {
  return (
    <div className={cn('space-y-1.5', className)}>
      {label && (
        <label
          htmlFor={htmlFor}
          className="block text-xs font-semibold text-navy-900 dark:text-slate-200"
        >
          {label}
          {required && <span className="ml-0.5 text-rose-500">*</span>}
        </label>
      )}
      {children}
      {error ? (
        <p className="text-[11px] font-medium text-rose-600 dark:text-rose-400">{error}</p>
      ) : (
        hint && <p className="text-[11px] text-slate-500 dark:text-slate-400">{hint}</p>
      )}
    </div>
  );
}
