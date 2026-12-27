import React from 'react';
import { Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { ThemeProvider } from './context/ThemeContext';
import { ToastProvider } from './context/ToastContext';
import { ProtectedRoute, PublicOnlyRoute } from './routes/ProtectedRoute';
import { DashboardLayout } from './layouts/DashboardLayout';

// Public
import { LandingPage } from './pages/public/LandingPage';
import { LoginPage } from './pages/public/LoginPage';
import { UnauthorizedPage } from './pages/public/UnauthorizedPage';
import { NotFoundPage } from './pages/public/NotFoundPage';

// Shared
import { AnnouncementsManagerPage } from './pages/shared/AnnouncementsManagerPage';

// Admin
import { AdminDashboardPage } from './pages/admin/AdminDashboardPage';
import { AdminStudentsPage } from './pages/admin/AdminStudentsPage';
import { AdminFacultyPage } from './pages/admin/AdminFacultyPage';
import { AdminDepartmentsPage } from './pages/admin/AdminDepartmentsPage';
import { AdminCoursesPage } from './pages/admin/AdminCoursesPage';
import { AdminEnrollmentsPage } from './pages/admin/AdminEnrollmentsPage';
import { AdminAttendancePage } from './pages/admin/AdminAttendancePage';
import { AdminExamsPage } from './pages/admin/AdminExamsPage';
import { AdminReportsPage } from './pages/admin/AdminReportsPage';
import { AdminAuditLogsPage } from './pages/admin/AdminAuditLogsPage';
import { AdminSettingsPage } from './pages/admin/AdminSettingsPage';

// Faculty
import { FacultyDashboardPage } from './pages/faculty/FacultyDashboardPage';
import { FacultyCoursesPage } from './pages/faculty/FacultyCoursesPage';
import { FacultyStudentsPage } from './pages/faculty/FacultyStudentsPage';
import { FacultyMarkAttendancePage } from './pages/faculty/FacultyMarkAttendancePage';
import { FacultyAttendanceHistoryPage } from './pages/faculty/FacultyAttendanceHistoryPage';
import { FacultyMarksPage } from './pages/faculty/FacultyMarksPage';
import { FacultyReportsPage } from './pages/faculty/FacultyReportsPage';
import { FacultyProfilePage } from './pages/faculty/FacultyProfilePage';

// Student
import { StudentDashboardPage } from './pages/student/StudentDashboardPage';
import { StudentCoursesPage } from './pages/student/StudentCoursesPage';
import { StudentAttendancePage } from './pages/student/StudentAttendancePage';
import { StudentResultsPage } from './pages/student/StudentResultsPage';
import { StudentPerformancePage } from './pages/student/StudentPerformancePage';
import { StudentTranscriptPage } from './pages/student/StudentTranscriptPage';
import { StudentProfilePage } from './pages/student/StudentProfilePage';

import { ROLES } from './utils/format';

export default function App() {
  return (
    <ThemeProvider>
      <ToastProvider>
        <AuthProvider>
          <Routes>
            {/* Public Pages */}
            <Route path="/" element={<LandingPage />} />
            <Route element={<PublicOnlyRoute />}>
              <Route path="/login" element={<LoginPage />} />
            </Route>
            <Route path="/unauthorized" element={<UnauthorizedPage />} />

            {/* Admin Portal */}
            <Route element={<ProtectedRoute allowedRoles={[ROLES.ADMIN]} />}>
              <Route element={<DashboardLayout />}>
                <Route path="/admin" element={<Navigate to="/admin/dashboard" replace />} />
                <Route path="/admin/dashboard" element={<AdminDashboardPage />} />
                <Route path="/admin/students" element={<AdminStudentsPage />} />
                <Route path="/admin/faculty" element={<AdminFacultyPage />} />
                <Route path="/admin/departments" element={<AdminDepartmentsPage />} />
                <Route path="/admin/courses" element={<AdminCoursesPage />} />
                <Route path="/admin/enrollments" element={<AdminEnrollmentsPage />} />
                <Route path="/admin/attendance" element={<AdminAttendancePage />} />
                <Route path="/admin/examinations" element={<AdminExamsPage />} />
                <Route path="/admin/announcements" element={<AnnouncementsManagerPage />} />
                <Route path="/admin/reports" element={<AdminReportsPage />} />
                <Route path="/admin/audit-logs" element={<AdminAuditLogsPage />} />
                <Route path="/admin/settings" element={<AdminSettingsPage />} />
              </Route>
            </Route>

            {/* Faculty Portal */}
            <Route element={<ProtectedRoute allowedRoles={[ROLES.FACULTY]} />}>
              <Route element={<DashboardLayout />}>
                <Route path="/faculty" element={<Navigate to="/faculty/dashboard" replace />} />
                <Route path="/faculty/dashboard" element={<FacultyDashboardPage />} />
                <Route path="/faculty/courses" element={<FacultyCoursesPage />} />
                <Route path="/faculty/students" element={<FacultyStudentsPage />} />
                <Route path="/faculty/attendance/mark" element={<FacultyMarkAttendancePage />} />
                <Route path="/faculty/attendance/history" element={<FacultyAttendanceHistoryPage />} />
                <Route path="/faculty/marks" element={<FacultyMarksPage />} />
                <Route path="/faculty/reports" element={<FacultyReportsPage />} />
                <Route path="/faculty/announcements" element={<AnnouncementsManagerPage />} />
                <Route path="/faculty/profile" element={<FacultyProfilePage />} />
              </Route>
            </Route>

            {/* Student Portal */}
            <Route element={<ProtectedRoute allowedRoles={[ROLES.STUDENT]} />}>
              <Route element={<DashboardLayout />}>
                <Route path="/student" element={<Navigate to="/student/dashboard" replace />} />
                <Route path="/student/dashboard" element={<StudentDashboardPage />} />
                <Route path="/student/courses" element={<StudentCoursesPage />} />
                <Route path="/student/attendance" element={<StudentAttendancePage />} />
                <Route path="/student/results" element={<StudentResultsPage />} />
                <Route path="/student/performance" element={<StudentPerformancePage />} />
                <Route path="/student/announcements" element={<AnnouncementsManagerPage />} />
                <Route path="/student/reports" element={<StudentTranscriptPage />} />
                <Route path="/student/profile" element={<StudentProfilePage />} />
              </Route>
            </Route>

            {/* 404 Catch-All */}
            <Route path="*" element={<NotFoundPage />} />
          </Routes>
        </AuthProvider>
      </ToastProvider>
    </ThemeProvider>
  );
}
