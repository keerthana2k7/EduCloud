import React from 'react';
import { cn } from '../../utils/format';

export function Skeleton({ className }) {
  return <div className={cn('ec-skeleton', className)} aria-hidden="true" />;
}

export function StatCardSkeleton() {
  return (
    <div className="ec-card p-5">
      <div className="flex items-start justify-between gap-4">
        <div className="flex-1 space-y-2.5">
          <Skeleton className="h-3.5 w-24" />
          <Skeleton className="h-8 w-20" />
          <Skeleton className="h-3 w-32" />
        </div>
        <Skeleton className="h-11 w-11 rounded-xl" />
      </div>
    </div>
  );
}

export function DashboardSkeleton() {
  return (
    <div className="space-y-6 animate-fade-in" aria-busy="true" aria-label="Loading dashboard">
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCardSkeleton />
        <StatCardSkeleton />
        <StatCardSkeleton />
        <StatCardSkeleton />
      </div>
      <div className="grid grid-cols-1 gap-5 xl:grid-cols-3">
        <div className="ec-card p-5 xl:col-span-2">
          <Skeleton className="mb-4 h-4 w-48" />
          <Skeleton className="h-64 w-full rounded-xl" />
        </div>
        <div className="ec-card p-5">
          <Skeleton className="mb-4 h-4 w-36" />
          <div className="space-y-3">
            <Skeleton className="h-16 w-full rounded-xl" />
            <Skeleton className="h-16 w-full rounded-xl" />
            <Skeleton className="h-16 w-full rounded-xl" />
          </div>
        </div>
      </div>
    </div>
  );
}
