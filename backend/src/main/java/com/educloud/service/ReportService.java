package com.educloud.service;

import com.educloud.dto.attendance.LowAttendanceWarningResponse;
import com.educloud.dto.dashboard.AdminDashboardResponse;
import com.educloud.entity.Examination;
import com.educloud.entity.Mark;
import com.educloud.entity.Student;
import com.educloud.exception.ResourceNotFoundException;
import com.educloud.repository.ExaminationRepository;
import com.educloud.repository.MarkRepository;
import com.educloud.repository.StudentRepository;
import com.educloud.security.AccessControlService;
import com.educloud.security.EduCloudUserPrincipal;
import com.educloud.util.CsvUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
public class ReportService {

    private final StudentRepository studentRepository;
    private final ExaminationRepository examinationRepository;
    private final MarkRepository markRepository;
    private final DashboardService dashboardService;
    private final AttendanceService attendanceService;
    private final AccessControlService accessControlService;

    public ReportService(StudentRepository studentRepository,
                         ExaminationRepository examinationRepository,
                         MarkRepository markRepository,
                         DashboardService dashboardService,
                         AttendanceService attendanceService,
                         AccessControlService accessControlService) {
        this.studentRepository = studentRepository;
        this.examinationRepository = examinationRepository;
        this.markRepository = markRepository;
        this.dashboardService = dashboardService;
        this.attendanceService = attendanceService;
        this.accessControlService = accessControlService;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getAnalytics(BigDecimal threshold, EduCloudUserPrincipal principal) {
        AdminDashboardResponse kpis = dashboardService.getAdminDashboard(principal);
        List<LowAttendanceWarningResponse> warnings = attendanceService.listWarnings(threshold, principal);
        return Map.of(
                "summary", kpis,
                "warningThreshold", threshold != null ? threshold : AttendanceService.DEFAULT_WARNING_THRESHOLD,
                "lowAttendanceWarnings", warnings
        );
    }

    @Transactional(readOnly = true)
    public String exportStudentsCsv() {
        StringBuilder sb = new StringBuilder();
        sb.append(CsvUtil.row("Registration Number", "Full Name", "Email", "Department", "Semester", "Academic Year", "Status"));
        for (Student s : studentRepository.findAll()) {
            sb.append(CsvUtil.row(
                    s.getRegistrationNumber(),
                    s.getUser().getFullName(),
                    s.getUser().getEmail(),
                    s.getDepartment().getCode(),
                    s.getSemester(),
                    s.getAcademicYear(),
                    s.getStatus().name()
            ));
        }
        return sb.toString();
    }

    @Transactional(readOnly = true)
    public String exportAttendanceWarningsCsv(BigDecimal threshold, EduCloudUserPrincipal principal) {
        StringBuilder sb = new StringBuilder();
        sb.append(CsvUtil.row("Registration Number", "Student Name", "Department", "Course Code", "Course Name", "Attended", "Total", "Percentage"));
        for (LowAttendanceWarningResponse w : attendanceService.listWarnings(threshold, principal)) {
            sb.append(CsvUtil.row(
                    w.registrationNumber(),
                    w.studentName(),
                    w.departmentCode(),
                    w.courseCode(),
                    w.courseName(),
                    w.attendedSessions(),
                    w.totalSessions(),
                    w.percentage()
            ));
        }
        return sb.toString();
    }

    @Transactional(readOnly = true)
    public String exportMarksCsv(Long examinationId, EduCloudUserPrincipal principal) {
        Examination exam = examinationRepository.findById(examinationId)
                .orElseThrow(() -> new ResourceNotFoundException("Examination not found with id: " + examinationId));
        accessControlService.requireCanManageCourse(principal, exam.getCourse().getId());

        StringBuilder sb = new StringBuilder();
        sb.append(CsvUtil.row("Course Code", "Examination", "Registration Number", "Student Name", "Marks Obtained", "Max Marks", "Grade", "Grade Point"));
        for (Mark m : markRepository.findByExaminationIdWithStudent(examinationId)) {
            sb.append(CsvUtil.row(
                    exam.getCourse().getCourseCode(),
                    exam.getTitle(),
                    m.getStudent().getRegistrationNumber(),
                    m.getStudent().getUser().getFullName(),
                    m.getMarksObtained(),
                    exam.getMaxMarks(),
                    m.getGradeLetter(),
                    m.getGradePoint()
            ));
        }
        return sb.toString();
    }
}
