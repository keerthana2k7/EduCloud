import React from 'react';
import { Cloud, GraduationCap } from 'lucide-react';
import { cn } from '../../utils/format';

export function BrandLogo({ collapsed = false, inverted = false, className }) {
  return (
    <div className={cn('inline-flex items-center gap-2.5 select-none', className)}>
      <div
        className={cn(
          'relative flex h-9 w-9 shrink-0 items-center justify-center rounded-xl shadow-glow',
          inverted
            ? 'bg-gradient-to-br from-brand-400 to-brand-600 text-white'
            : 'bg-gradient-to-br from-navy-900 via-brand-700 to-brand-500 text-white'
        )}
      >
        <Cloud className="h-5 w-5" strokeWidth={2.2} />
        <GraduationCap className="absolute -bottom-0.5 -right-0.5 h-3.5 w-3.5 rounded-full bg-white p-0.5 text-brand-700 dark:bg-navy-950 dark:text-brand-300" />
      </div>
      {!collapsed && (
        <div className="leading-none">
          <div
            className={cn(
              'text-[15px] font-bold tracking-tight',
              inverted ? 'text-white' : 'text-navy-900 dark:text-white'
            )}
          >
            Edu<span className={inverted ? 'text-brand-300' : 'text-brand-600 dark:text-brand-400'}>Cloud</span>
          </div>
          <div
            className={cn(
              'mt-0.5 text-[10px] font-medium uppercase tracking-widest',
              inverted ? 'text-slate-300/80' : 'text-slate-500 dark:text-slate-400'
            )}
          >
            Academic OS
          </div>
        </div>
      )}
    </div>
  );
}
