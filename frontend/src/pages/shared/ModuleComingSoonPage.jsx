import React from 'react';
import { Link } from 'react-router-dom';
import { Layers, ArrowLeft } from 'lucide-react';
import { Card } from '../../components/ui/Card';
import { Badge } from '../../components/ui/Badge';
import { Button } from '../../components/ui/Button';
import { useAuth } from '../../context/AuthContext';

export function ModuleComingSoonPage({ title, description, endpointHint }) {
  const { dashboardPath } = useAuth();

  return (
    <div className="animate-fade-in">
      <Card className="mx-auto max-w-2xl p-8 text-center sm:p-10">
        <div className="mx-auto mb-4 flex h-14 w-14 items-center justify-center rounded-2xl bg-brand-50 text-brand-600 dark:bg-brand-500/15 dark:text-brand-300">
          <Layers className="h-6 w-6" />
        </div>
        <Badge tone="brand">Scheduled for Module 7</Badge>
        <h1 className="mt-3 text-2xl font-bold tracking-tight text-navy-900 dark:text-white">
          {title}
        </h1>
        <p className="mx-auto mt-2 max-w-lg text-sm leading-relaxed text-slate-600 dark:text-slate-400">
          {description ||
            'The backend REST API for this module is ready. Full interactive UI integration is scheduled for Module 7 of the EduCloud roadmap.'}
        </p>
        {endpointHint && (
          <div className="mt-4 inline-flex items-center rounded-xl border border-slate-200 bg-slate-50 px-3.5 py-2 font-mono text-xs text-slate-700 dark:border-slate-800 dark:bg-navy-950/70 dark:text-slate-300">
            Backend API: {endpointHint}
          </div>
        )}
        <div className="mt-6">
          <Link to={dashboardPath}>
            <Button variant="secondary">
              <ArrowLeft className="h-4 w-4" />
              Back to Dashboard
            </Button>
          </Link>
        </div>
      </Card>
    </div>
  );
}
