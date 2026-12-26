/**
 * Shared role, formatting, and class-name helper utilities.
 */

export function cn(...classes) {
  return classes.filter(Boolean).join(' ');
}

export const ROLES = {
  ADMIN: 'ROLE_ADMIN',
  FACULTY: 'ROLE_FACULTY',
  STUDENT: 'ROLE_STUDENT',
};

export function getPrimaryRole(roles = []) {
  if (roles.includes(ROLES.ADMIN)) return ROLES.ADMIN;
  if (roles.includes(ROLES.FACULTY)) return ROLES.FACULTY;
  if (roles.includes(ROLES.STUDENT)) return ROLES.STUDENT;
  return null;
}

export function getRoleLabel(role) {
  switch (role) {
    case ROLES.ADMIN:
      return 'Administrator';
    case ROLES.FACULTY:
      return 'Faculty';
    case ROLES.STUDENT:
      return 'Student';
    default:
      return 'Member';
  }
}

export function getDashboardPathForRoles(roles = []) {
  const primary = getPrimaryRole(roles);
  switch (primary) {
    case ROLES.ADMIN:
      return '/admin/dashboard';
    case ROLES.FACULTY:
      return '/faculty/dashboard';
    case ROLES.STUDENT:
      return '/student/dashboard';
    default:
      return '/unauthorized';
  }
}

export function getInitials(name = '') {
  const parts = String(name).trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return 'EC';
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
}

export function formatPercent(value, decimals = 1) {
  const num = Number(value);
  if (Number.isNaN(num)) return '0.0%';
  return `${num.toFixed(decimals)}%`;
}

export function formatNumber(value) {
  const num = Number(value);
  if (Number.isNaN(num)) return '0';
  return new Intl.NumberFormat('en-US').format(num);
}

export function formatGpa(value) {
  const num = Number(value);
  if (Number.isNaN(num)) return '0.00';
  return num.toFixed(2);
}

export function formatRelativeDate(isoString) {
  if (!isoString) return '';
  const date = new Date(isoString);
  if (Number.isNaN(date.getTime())) return '';
  const diffMs = Date.now() - date.getTime();
  const diffMin = Math.floor(diffMs / 60000);
  if (diffMin < 1) return 'Just now';
  if (diffMin < 60) return `${diffMin}m ago`;
  const diffHr = Math.floor(diffMin / 60);
  if (diffHr < 24) return `${diffHr}h ago`;
  const diffDay = Math.floor(diffHr / 24);
  if (diffDay < 7) return `${diffDay}d ago`;
  return date.toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' });
}

export function extractApiError(err, fallback = 'Something went wrong. Please try again.') {
  const data = err?.response?.data;
  if (data?.message) return data.message;
  if (err?.code === 'ERR_NETWORK') {
    return 'Unable to reach the EduCloud API server. Ensure the backend is running on port 8080.';
  }
  if (err?.response?.status === 429) {
    return 'Too many attempts. Please wait a moment and try again.';
  }
  return err?.message || fallback;
}

export function readCookie(name) {
  const escaped = name.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const match = document.cookie.match(new RegExp(`(?:^|; )${escaped}=([^;]*)`));
  return match ? decodeURIComponent(match[1]) : null;
}
