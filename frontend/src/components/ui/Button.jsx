import React from 'react';
import { Loader2 } from 'lucide-react';
import { cn } from '../../utils/format';

const VARIANTS = {
  primary:
    'bg-brand-600 text-white shadow-sm hover:bg-brand-700 focus-visible:ring-brand-500/40 dark:bg-brand-500 dark:hover:bg-brand-400 dark:text-white',
  secondary:
    'border border-slate-300 bg-white text-navy-900 hover:bg-slate-50 focus-visible:ring-brand-500/25 dark:border-slate-700 dark:bg-surface-darkCard dark:text-slate-100 dark:hover:bg-slate-800/80',
  ghost:
    'text-slate-600 hover:bg-slate-100 hover:text-navy-900 focus-visible:ring-brand-500/25 dark:text-slate-300 dark:hover:bg-slate-800 dark:hover:text-white',
  danger:
    'bg-rose-600 text-white shadow-sm hover:bg-rose-700 focus-visible:ring-rose-500/40 dark:bg-rose-500 dark:hover:bg-rose-400',
  navy:
    'bg-navy-900 text-white shadow-sm hover:bg-navy-800 focus-visible:ring-navy-500/40 dark:bg-slate-100 dark:text-navy-950 dark:hover:bg-white',
};

const SIZES = {
  sm: 'h-8 px-3 text-xs gap-1.5 rounded-lg',
  md: 'h-10 px-4 text-sm gap-2 rounded-xl',
  lg: 'h-11 px-5 text-sm gap-2 rounded-xl',
  icon: 'h-9 w-9 p-0 rounded-xl',
};

export function Button({
  children,
  className,
  variant = 'primary',
  size = 'md',
  loading = false,
  disabled = false,
  type = 'button',
  ...props
}) {
  return (
    <button
      type={type}
      disabled={disabled || loading}
      className={cn(
        'inline-flex items-center justify-center font-medium transition focus:outline-none focus-visible:ring-4 disabled:cursor-not-allowed disabled:opacity-60',
        VARIANTS[variant] || VARIANTS.primary,
        SIZES[size] || SIZES.md,
        className
      )}
      {...props}
    >
      {loading && <Loader2 className="h-4 w-4 animate-spin" aria-hidden="true" />}
      {children}
    </button>
  );
}
