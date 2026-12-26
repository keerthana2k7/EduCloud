import {
  LayoutDashboard,
  Users,
  GraduationCap,
  Building2,
  BookOpen,
  ClipboardList,
  CalendarCheck2,
  Award,
  Megaphone,
  FileBarChart2,
  ShieldCheck,
  Settings,
  UserCircle2,
  FileText,
  TrendingUp,
} from 'lucide-react';
import { ROLES } from '../utils/format';

/**
 * Role-specific navigation maps.
 * Items marked `phase: 6` are fully live in Module 6; items marked `phase: 7`
 * render clean module preview states wired for Module 7 integration.
 */
export const ROLE_NAVIGATION = {
  [ROLES.ADMIN]: [
    { label: 'Dashboard', to: '/admin/dashboard', icon: LayoutDashboard, section: 'Overview', phase: 6 },
    { label: 'Students', to: '/admin/students', icon: GraduationCap, section: 'Academics', phase: 7 },
    { label: 'Faculty', to: '/admin/faculty', icon: Users, section: 'Academics', phase: 7 },
    { label: 'Departments', to: '/admin/departments', icon: Building2, section: 'Academics', phase: 7 },
    { label: 'Courses', to: '/admin/courses', icon: BookOpen, section: 'Academics', phase: 7 },
    { label: 'Enrollments', to: '/admin/enrollments', icon: ClipboardList, section: 'Operations', phase: 7 },
    { label: 'Attendance', to: '/admin/attendance', icon: CalendarCheck2, section: 'Operations', phase: 7 },
    { label: 'Exams & Marks', to: '/admin/examinations', icon: Award, section: 'Operations', phase: 7 },
    { label: 'Announcements', to: '/admin/announcements', icon: Megaphone, section: 'Operations', phase: 7 },
    { label: 'Reports & CSV', to: '/admin/reports', icon: FileBarChart2, section: 'Governance', phase: 7 },
    { label: 'Audit Logs', to: '/admin/audit-logs', icon: ShieldCheck, section: 'Governance', phase: 7 },
    { label: 'Settings', to: '/admin/settings', icon: Settings, section: 'Governance', phase: 7 },
  ],
  [ROLES.FACULTY]: [
    { label: 'Dashboard', to: '/faculty/dashboard', icon: LayoutDashboard, section: 'Overview', phase: 6 },
    { label: 'Assigned Courses', to: '/faculty/courses', icon: BookOpen, section: 'Teaching', phase: 7 },
    { label: 'Student List', to: '/faculty/students', icon: GraduationCap, section: 'Teaching', phase: 7 },
    { label: 'Mark Attendance', to: '/faculty/attendance/mark', icon: CalendarCheck2, section: 'Operations', phase: 7 },
    { label: 'Attendance History', to: '/faculty/attendance/history', icon: ClipboardList, section: 'Operations', phase: 7 },
    { label: 'Enter Marks', to: '/faculty/marks', icon: Award, section: 'Operations', phase: 7 },
    { label: 'Reports', to: '/faculty/reports', icon: FileBarChart2, section: 'Insights', phase: 7 },
    { label: 'Announcements', to: '/faculty/announcements', icon: Megaphone, section: 'Communication', phase: 7 },
    { label: 'My Profile', to: '/faculty/profile', icon: UserCircle2, section: 'Account', phase: 7 },
  ],
  [ROLES.STUDENT]: [
    { label: 'Dashboard', to: '/student/dashboard', icon: LayoutDashboard, section: 'Overview', phase: 6 },
    { label: 'My Courses', to: '/student/courses', icon: BookOpen, section: 'Academics', phase: 7 },
    { label: 'Attendance', to: '/student/attendance', icon: CalendarCheck2, section: 'Academics', phase: 7 },
    { label: 'Results & GPA', to: '/student/results', icon: Award, section: 'Academics', phase: 7 },
    { label: 'Performance', to: '/student/performance', icon: TrendingUp, section: 'Insights', phase: 7 },
    { label: 'Announcements', to: '/student/announcements', icon: Megaphone, section: 'Updates', phase: 7 },
    { label: 'Transcript', to: '/student/reports', icon: FileText, section: 'Updates', phase: 7 },
    { label: 'My Profile', to: '/student/profile', icon: UserCircle2, section: 'Account', phase: 7 },
  ],
};

export const ROUTE_TITLES = {
  '/admin/dashboard': { title: 'Admin Dashboard', subtitle: 'Institution-wide metrics, enrollment balance, and attendance health' },
  '/faculty/dashboard': { title: 'Faculty Dashboard', subtitle: 'Assigned courses, enrolled cohorts, and low-attendance monitoring' },
  '/student/dashboard': { title: 'Student Dashboard', subtitle: 'Your CGPA, course attendance standing, and recent announcements' },
};
