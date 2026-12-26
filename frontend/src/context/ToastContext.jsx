import React, { createContext, useCallback, useContext, useMemo, useRef, useState } from 'react';
import { CheckCircle2, AlertCircle, Info, AlertTriangle, X } from 'lucide-react';
import { cn } from '../utils/format';

const ToastContext = createContext(null);

const TOAST_STYLES = {
  success: {
    icon: CheckCircle2,
    classes: 'border-emerald-200 bg-white text-navy-900 dark:border-emerald-500/30 dark:bg-surface-darkCard dark:text-slate-100',
    iconClass: 'text-emerald-500',
  },
  error: {
    icon: AlertCircle,
    classes: 'border-rose-200 bg-white text-navy-900 dark:border-rose-500/30 dark:bg-surface-darkCard dark:text-slate-100',
    iconClass: 'text-rose-500',
  },
  warning: {
    icon: AlertTriangle,
    classes: 'border-amber-200 bg-white text-navy-900 dark:border-amber-500/30 dark:bg-surface-darkCard dark:text-slate-100',
    iconClass: 'text-amber-500',
  },
  info: {
    icon: Info,
    classes: 'border-brand-200 bg-white text-navy-900 dark:border-brand-500/30 dark:bg-surface-darkCard dark:text-slate-100',
    iconClass: 'text-brand-500',
  },
};

export function ToastProvider({ children }) {
  const [toasts, setToasts] = useState([]);
  const idRef = useRef(0);

  const dismiss = useCallback((id) => {
    setToasts((prev) => prev.filter((t) => t.id !== id));
  }, []);

  const showToast = useCallback(
    ({ title, message, type = 'info', duration = 4200 }) => {
      const id = ++idRef.current;
      setToasts((prev) => [...prev.slice(-3), { id, title, message, type }]);
      if (duration > 0) {
        window.setTimeout(() => dismiss(id), duration);
      }
      return id;
    },
    [dismiss]
  );

  const value = useMemo(
    () => ({
      showToast,
      dismiss,
      success: (message, title = 'Success') => showToast({ title, message, type: 'success' }),
      error: (message, title = 'Error') => showToast({ title, message, type: 'error', duration: 5500 }),
      warning: (message, title = 'Notice') => showToast({ title, message, type: 'warning' }),
      info: (message, title = 'Info') => showToast({ title, message, type: 'info' }),
    }),
    [showToast, dismiss]
  );

  return (
    <ToastContext.Provider value={value}>
      {children}
      <div
        aria-live="polite"
        aria-atomic="false"
        className="pointer-events-none fixed bottom-4 right-4 z-[60] flex w-full max-w-sm flex-col gap-2.5 px-4 sm:px-0"
      >
        {toasts.map((toast) => {
          const style = TOAST_STYLES[toast.type] || TOAST_STYLES.info;
          const Icon = style.icon;
          return (
            <div
              key={toast.id}
              role="status"
              className={cn(
                'pointer-events-auto flex items-start gap-3 rounded-2xl border p-3.5 shadow-elevated animate-slide-in-right',
                style.classes
              )}
            >
              <Icon className={cn('mt-0.5 h-5 w-5 shrink-0', style.iconClass)} />
              <div className="min-w-0 flex-1">
                {toast.title && (
                  <p className="text-xs font-semibold text-navy-900 dark:text-white">{toast.title}</p>
                )}
                {toast.message && (
                  <p className="mt-0.5 text-xs leading-relaxed text-slate-600 dark:text-slate-300">
                    {toast.message}
                  </p>
                )}
              </div>
              <button
                type="button"
                onClick={() => dismiss(toast.id)}
                aria-label="Dismiss notification"
                className="rounded-lg p-1 text-slate-400 transition hover:bg-slate-100 hover:text-slate-700 dark:hover:bg-slate-800 dark:hover:text-slate-200"
              >
                <X className="h-3.5 w-3.5" />
              </button>
            </div>
          );
        })}
      </div>
    </ToastContext.Provider>
  );
}

export function useToast() {
  const ctx = useContext(ToastContext);
  if (!ctx) throw new Error('useToast must be used within ToastProvider');
  return ctx;
}
