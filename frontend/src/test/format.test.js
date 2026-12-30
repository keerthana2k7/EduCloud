import { describe, it, expect } from 'vitest';
import {
  ROLES,
  cn,
  extractApiError,
  formatGpa,
  formatPercent,
  getDashboardPathForRoles,
  getInitials,
  getPrimaryRole,
  getRoleLabel,
  readCookie,
} from '../utils/format';

describe('format utilities', () => {
  it('joins truthy class names with cn', () => {
    expect(cn('a', false, null, undefined, 'b', '')).toBe('a b');
  });

  it('resolves primary role with least-privilege precedence fallback', () => {
    expect(getPrimaryRole([ROLES.STUDENT])).toBe(ROLES.STUDENT);
    expect(getPrimaryRole([ROLES.FACULTY, ROLES.STUDENT])).toBe(ROLES.FACULTY);
    expect(getPrimaryRole([ROLES.STUDENT, ROLES.ADMIN])).toBe(ROLES.ADMIN);
    expect(getPrimaryRole([])).toBeNull();
  });

  it('maps roles to readable labels and dashboard paths', () => {
    expect(getRoleLabel(ROLES.ADMIN)).toBe('Administrator');
    expect(getRoleLabel(ROLES.FACULTY)).toBe('Faculty');
    expect(getRoleLabel(ROLES.STUDENT)).toBe('Student');
    expect(getDashboardPathForRoles([ROLES.ADMIN])).toBe('/admin/dashboard');
    expect(getDashboardPathForRoles([ROLES.FACULTY])).toBe('/faculty/dashboard');
    expect(getDashboardPathForRoles([ROLES.STUDENT])).toBe('/student/dashboard');
    expect(getDashboardPathForRoles([])).toBe('/unauthorized');
  });

  it('formats percentages, GPA, and initials safely', () => {
    expect(formatPercent(87.46)).toBe('87.5%');
    expect(formatPercent('invalid')).toBe('0.0%');
    expect(formatGpa(9.2)).toBe('9.20');
    expect(formatGpa(NaN)).toBe('0.00');
    expect(getInitials('Ananya Sharma')).toBe('AS');
    expect(getInitials('Kiran')).toBe('KI');
    expect(getInitials('')).toBe('EC');
  });

  it('extracts API error messages cleanly without exposing internals', () => {
    expect(extractApiError({ response: { data: { message: 'Invalid credentials' } } })).toBe('Invalid credentials');
    expect(extractApiError({ response: { status: 429 } })).toMatch(/too many attempts/i);
    expect(extractApiError({ code: 'ERR_NETWORK' })).toMatch(/unable to reach/i);
    expect(extractApiError({}, 'Fallback message')).toBe('Fallback message');
  });

  it('reads cookie values by exact name', () => {
    document.cookie = 'XSRF-TOKEN=abc123; path=/';
    expect(readCookie('XSRF-TOKEN')).toBe('abc123');
    expect(readCookie('MISSING-COOKIE')).toBeNull();
  });
});
