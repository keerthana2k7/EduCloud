import React from 'react';
import { Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { ThemeProvider } from './context/ThemeContext';
import { ToastProvider } from './context/ToastContext';
import { ProtectedRoute, PublicOnlyRoute } from './routes/ProtectedRoute';
import { DashboardLayout } from './layouts/DashboardLayout';
import { LandingPage } from './pages/public/LandingPage';
import { LoginPage } from './pages/public/LoginPage';
import { UnauthorizedPage } from './pages/public/UnauthorizedPage';
import { NotFoundPage } from './pages/public/NotFoundPage';
import { AdminDashboardPage } from './pages/admin/AdminDashboardPage';
import { FacultyDashboardPage } from './pages/faculty/FacultyDashboardPage';
import { StudentDashboardPage } from './pages/student/StudentDashboardPage';
import { ModuleComingSoonPage } from './pages/shared/ModuleComingSoonPage';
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
                <Route path="/admin/students" element={<ModuleComingSoonPage title="Student Directory" endpointHint="/api/v1/students" />} />
                <Route path="/admin/faculty" element={<ModuleComingSoonPage title="Faculty Management" endpointHint="/api/v1/faculty" />} />
                <Route path="/admin/departments" element={<ModuleComingSoonPage title="Departments" endpointHint="/api/v1/departments" />} />
                <Route path="/admin/courses" element={<ModuleComingSoonPage title="Course Catalog" endpointHint="/api/v1/courses" />} />
                <Route path="/admin/enrollments" element={<ModuleComingSoonPage title="Enrollments" endpointHint="/api/v1/enrollments" />} />
                <Route path="/admin/attendance" element={<ModuleComingSoonPage title="Attendance Monitor" endpointHint="/api/v1/attendance" />} />
                <Route path="/admin/examinations" element={<ModuleComingSoonPage title="Examinations & Marks" endpointHint="/api/v1/examinations & /api/v1/marks" />} />
                <Route path="/admin/announcements" element={<ModuleComingSoonPage title="Announcements Manager" endpointHint="/api/v1/announcements" />} />
                <Route path="/admin/reports" element={<ModuleComingSoonPage title="Reports & CSV Exports" endpointHint="/api/v1/reports" />} />
                <Route path="/admin/audit-logs" element={<ModuleComingSoonPage title="Security Audit Logs" endpointHint="/api/v1/audit-logs" />} />
                <Route path="/admin/settings" element={<ModuleComingSoonPage title="Platform Settings" endpointHint="/api/v1/auth/change-password" />} />
              </Route>
            </Route>

            {/* Faculty Portal */}
            <Route element={<ProtectedRoute allowedRoles={[ROLES.FACULTY]} />}>
              <Route element={<DashboardLayout />}>
                <Route path="/faculty" element={<Navigate to="/faculty/dashboard" replace />} />
                <Route path="/faculty/dashboard" element={<FacultyDashboardPage />} />
                <Route path="/faculty/courses" element={<ModuleComingSoonPage title="Assigned Courses" endpointHint="/api/v1/faculty/me/courses" />} />
                <Route path="/faculty/students" element={<ModuleComingSoonPage title="Student Roster" endpointHint="/api/v1/enrollments" />} />
                <Route path="/faculty/attendance/mark" element={<ModuleComingSoonPage title="Mark Attendance" endpointHint="/api/v1/attendance/bulk" />} />
                <Route path="/faculty/attendance/history" element={<ModuleComingSoonPage title="Attendance History" endpointHint="/api/v1/attendance" />} />
                <Route path="/faculty/marks" element={<ModuleComingSoonPage title="Enter Exam Marks" endpointHint="/api/v1/marks" />} />
                <Route path="/faculty/reports" element={<ModuleComingSoonPage title="Performance Reports" endpointHint="/api/v1/reports" />} />
                <Route path="/faculty/announcements" element={<ModuleComingSoonPage title="Course Announcements" endpointHint="/api/v1/announcements" />} />
                <Route path="/faculty/profile" element={<ModuleComingSoonPage title="Faculty Profile" endpointHint="/api/v1/faculty/me" />} />
              </Route>
            </Route>

            {/* Student Portal */}
            <Route element={<ProtectedRoute allowedRoles={[ROLES.STUDENT]} />}>
              <Route element={<DashboardLayout />}>
                <Route path="/student" element={<Navigate to="/student/dashboard" replace />} />
                <Route path="/student/dashboard" element={<StudentDashboardPage />} />
                <Route path="/student/courses" element={<ModuleComingSoonPage title="My Enrolled Courses" endpointHint="/api/v1/enrollments" />} />
                <Route path="/student/attendance" element={<ModuleComingSoonPage title="Attendance Details" endpointHint="/api/v1/attendance" />} />
                <Route path="/student/results" element={<ModuleComingSoonPage title="Results & GPA" endpointHint="/api/v1/marks" />} />
                <Route path="/student/performance" element={<ModuleComingSoonPage title="Performance Charts" endpointHint="/api/v1/marks" />} />
                <Route path="/student/announcements" element={<ModuleComingSoonPage title="Announcements" endpointHint="/api/v1/announcements" />} />
                <Route path="/student/reports" element={<ModuleComingSoonPage title="Printable Transcript" endpointHint="/api/v1/marks" />} />
                <Route path="/student/profile" element={<ModuleComingSoonPage title="Student Profile" endpointHint="/api/v1/students/me" />} />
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
