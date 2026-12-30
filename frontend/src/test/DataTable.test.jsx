import React from 'react';
import { describe, it, expect } from 'vitest';
import { render, screen } from '@testing-library/react';
import { DataTable } from '../components/ui/DataTable';

describe('DataTable', () => {
  it('supports composite function keyField without duplicate-key collisions', () => {
    const rows = [
      { studentId: 7, courseId: 101, courseCode: 'CS101' },
      { studentId: 7, courseId: 102, courseCode: 'CS102' },
    ];

    render(
      <DataTable
        rows={rows}
        keyField={(r) => `${r.studentId}-${r.courseId}`}
        columns={[{ key: 'courseCode', header: 'Course' }]}
      />
    );

    expect(screen.getByText('CS101')).toBeInTheDocument();
    expect(screen.getByText('CS102')).toBeInTheDocument();
  });

  it('renders empty state when rows are empty', () => {
    render(
      <DataTable
        rows={[]}
        emptyTitle="No warnings found"
        columns={[{ key: 'name', header: 'Name' }]}
      />
    );

    expect(screen.getByText('No warnings found')).toBeInTheDocument();
  });
});
