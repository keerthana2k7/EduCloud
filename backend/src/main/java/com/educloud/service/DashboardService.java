package com.educloud.service;

import com.educloud.dto.attendance.AttendanceSummaryResponse;
import com.educloud.dto.dashboard.AdminDashboardResponse;
import com.educloud.dto.dashboard.FacultyDashboardResponse;
import com.educloud.dto.dashboard.StudentDashboardResponse;
import com.educloud.dto.mark.StudentTranscriptResponse;
import com.educloud.entity.Faculty;
import com.educloud.entity.FacultyCourse;
import com.educloud.entity.Student;
import com.educloud.entity.enums.EnrollmentStatus;
import com.educloud.entity.enums.FacultyStatus;
import com.educloud.entity.enums.StudentStatus;
import com.educloud.exception.ResourceNotFoundException;
import com.educloud.repository.AttendanceRepository;
import com.educloud.repository.AuditLogRepository;
import com.educloud.repository.CourseRepository;
import com.educloud.repository.DepartmentRepository;
import com.educloud.repository.EnrollmentRepository;
import com.educloud.repository.FacultyCourseRepository;
import com.educloud.repository.FacultyRepository;
import com.educloud.repository.StudentRepository;
import com.educloud.security.EduCloudUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class DashboardService {

    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final CourseRepository courseRepository;
    private final DepartmentRepository departmentRepository;
    private final AttendanceRepository attendanceRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final FacultyCourseRepository facultyCourseRepository;
    private final AuditLogRepository auditLogRepository;
    private final AttendanceService attendanceService;
    private final MarkService markService;
    private final AnnouncementService announcementService;

    public DashboardService(StudentRepository studentRepository,
                            FacultyRepository facultyRepository,
                            CourseRepository courseRepository,
                            DepartmentRepository departmentRepository,
                            AttendanceRepository attendanceRepository,
                            EnrollmentRepository enrollmentRepository,
                            FacultyCourseRepository facultyCourseRepository,
                            AuditLogRepository auditLogRepository,
                            AttendanceService attendanceService,
                            MarkService markService,
                            AnnouncementService announcementService) {
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.courseRepository = courseRepository;
        this.departmentRepository = departmentRepository;
        this.attendanceRepository = attendanceRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.facultyCourseRepository = facultyCourseRepository;
        this.auditLogRepository = auditLogRepository;
        this.attendanceService = attendanceService;
        this.markService = markService;
        this.announcementService = announcementService;
    }

    @Transactional(readOnly = true)
    public AdminDashboardResponse getAdminDashboard(EduCloudUserPrincipal principal) {
        long totalSessions = attendanceRepository.count();
        long attendedSessions = attendanceRepository.countAttendedSessions();
        BigDecimal overallRate = AttendanceService.calculatePercentage(attendedSessions, totalSessions);

        long lowAttendanceCount = attendanceService.listWarnings(AttendanceService.DEFAULT_WARNING_THRESHOLD, principal).size();

        List<AdminDashboardResponse.DepartmentDistributionItem> distribution = studentRepository
                .countActiveStudentsByDepartment()
                .stream()
                .map(d -> new AdminDashboardResponse.DepartmentDistributionItem(
                        d.getDepartmentCode(),
                        d.getDepartmentName(),
                        d.getStudentCount()
                ))
                .toList();

        return new AdminDashboardResponse(
                studentRepository.count(),
                studentRepository.countByStatus(StudentStatus.ACTIVE),
                facultyRepository.count(),
                facultyRepository.countByStatus(FacultyStatus.ACTIVE),
                courseRepository.countByActiveTrue(),
                departmentRepository.count(),
                overallRate,
                lowAttendanceCount,
                auditLogRepository.count(),
                distribution
        );
    }

    @Transactional(readOnly = true)
    public FacultyDashboardResponse getFacultyDashboard(EduCloudUserPrincipal principal) {
        Faculty faculty = facultyRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Faculty profile not found for current user."));

        List<FacultyCourse> assigned = facultyCourseRepository.findByFacultyIdWithCourse(faculty.getId());
        long totalEnrolled = 0;

        List<FacultyDashboardResponse.AssignedCourseOverview> overviews = assigned.stream().map(fc -> {
            long count = enrollmentRepository.countByCourseIdAndStatus(fc.getCourse().getId(), EnrollmentStatus.ENROLLED);
            return new FacultyDashboardResponse.AssignedCourseOverview(
                    fc.getCourse().getId(),
                    fc.getCourse().getCourseCode(),
                    fc.getCourse().getCourseName(),
                    fc.getCourse().getSemester(),
                    fc.getAcademicYear(),
                    count
            );
        }).toList();

        for (FacultyDashboardResponse.AssignedCourseOverview o : overviews) {
            totalEnrolled += o.enrolledCount();
        }

        long lowCount = attendanceService.listWarnings(AttendanceService.DEFAULT_WARNING_THRESHOLD, principal).size();

        return new FacultyDashboardResponse(
                faculty.getId(),
                faculty.getEmployeeCode(),
                faculty.getDepartment().getName(),
                assigned.size(),
                totalEnrolled,
                lowCount,
                overviews
        );
    }

    @Transactional(readOnly = true)
    public StudentDashboardResponse getStudentDashboard(EduCloudUserPrincipal principal) {
        Student student = studentRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for current user."));

        long enrolledCourses = enrollmentRepository.findByStudentIdWithCourse(student.getId()).stream()
                .filter(e -> e.getStatus() == EnrollmentStatus.ENROLLED)
                .count();

        AttendanceSummaryResponse attendance = attendanceService.getSummaryByStudent(
                student.getId(), AttendanceService.DEFAULT_WARNING_THRESHOLD
        );
        StudentTranscriptResponse transcript = markService.getTranscript(student.getId());
        long announcementsCount = announcementService.listVisible(principal).size();

        return new StudentDashboardResponse(
                student.getId(),
                student.getRegistrationNumber(),
                student.getDepartment().getName(),
                student.getSemester(),
                enrolledCourses,
                attendance.overallPercentage(),
                attendance.hasWarning(),
                transcript.cgpa(),
                announcementsCount,
                attendance.courses()
        );
    }
}
