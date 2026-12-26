package com.educloud.service;

import com.educloud.audit.AuditLogService;
import com.educloud.dto.attendance.AttendanceMarkRequest;
import com.educloud.dto.attendance.AttendanceResponse;
import com.educloud.dto.attendance.AttendanceSummaryResponse;
import com.educloud.dto.attendance.AttendanceUpdateRequest;
import com.educloud.dto.attendance.BulkAttendanceRequest;
import com.educloud.dto.attendance.LowAttendanceWarningResponse;
import com.educloud.entity.Attendance;
import com.educloud.entity.Course;
import com.educloud.entity.Enrollment;
import com.educloud.entity.Faculty;
import com.educloud.entity.Student;
import com.educloud.entity.User;
import com.educloud.entity.enums.EnrollmentStatus;
import com.educloud.exception.BadRequestException;
import com.educloud.exception.ConflictException;
import com.educloud.exception.ResourceNotFoundException;
import com.educloud.repository.AttendanceRepository;
import com.educloud.repository.CourseRepository;
import com.educloud.repository.EnrollmentRepository;
import com.educloud.repository.FacultyCourseRepository;
import com.educloud.repository.FacultyRepository;
import com.educloud.repository.StudentRepository;
import com.educloud.repository.UserRepository;
import com.educloud.security.AccessControlService;
import com.educloud.security.EduCloudUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AttendanceService {

    public static final BigDecimal DEFAULT_WARNING_THRESHOLD = new BigDecimal("75.00");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final AttendanceRepository attendanceRepository;
    private final StudentRepository studentRepository;
    private final CourseRepository courseRepository;
    private final FacultyRepository facultyRepository;
    private final FacultyCourseRepository facultyCourseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;
    private final AccessControlService accessControlService;
    private final AuditLogService auditLogService;

    public AttendanceService(AttendanceRepository attendanceRepository,
                             StudentRepository studentRepository,
                             CourseRepository courseRepository,
                             FacultyRepository facultyRepository,
                             FacultyCourseRepository facultyCourseRepository,
                             EnrollmentRepository enrollmentRepository,
                             UserRepository userRepository,
                             AccessControlService accessControlService,
                             AuditLogService auditLogService) {
        this.attendanceRepository = attendanceRepository;
        this.studentRepository = studentRepository;
        this.courseRepository = courseRepository;
        this.facultyRepository = facultyRepository;
        this.facultyCourseRepository = facultyCourseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.userRepository = userRepository;
        this.accessControlService = accessControlService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public AttendanceResponse markSingle(AttendanceMarkRequest request, EduCloudUserPrincipal principal, String ipAddress) {
        accessControlService.requireCanManageCourse(principal, request.courseId());

        Course course = findCourseOrThrow(request.courseId());
        Student student = findStudentOrThrow(request.studentId());
        requireEnrolled(student.getId(), course.getId());

        if (attendanceRepository.existsByStudentIdAndCourseIdAndAttendanceDate(
                student.getId(), course.getId(), request.attendanceDate())) {
            throw new ConflictException("Attendance already marked for " + student.getRegistrationNumber()
                    + " in " + course.getCourseCode() + " on " + request.attendanceDate());
        }

        Faculty marker = facultyRepository.findByUserId(principal.getId()).orElse(null);
        Attendance attendance = new Attendance();
        attendance.setStudent(student);
        attendance.setCourse(course);
        attendance.setMarkedByFaculty(marker);
        attendance.setAttendanceDate(request.attendanceDate());
        attendance.setStatus(request.status());
        attendance.setRemarks(trimToNull(request.remarks()));

        Attendance saved = attendanceRepository.save(attendance);
        auditLogService.record(
                findActor(principal.getId()),
                "ATTENDANCE_MARKED",
                "ATTENDANCE",
                String.valueOf(saved.getId()),
                Map.of(
                        "courseCode", course.getCourseCode(),
                        "registrationNumber", student.getRegistrationNumber(),
                        "date", request.attendanceDate().toString(),
                        "status", request.status().name()
                ),
                ipAddress
        );
        return toResponse(saved);
    }

    @Transactional
    public List<AttendanceResponse> markBulk(BulkAttendanceRequest request, EduCloudUserPrincipal principal, String ipAddress) {
        accessControlService.requireCanManageCourse(principal, request.courseId());

        Course course = findCourseOrThrow(request.courseId());
        Faculty marker = facultyRepository.findByUserId(principal.getId()).orElse(null);

        Set<Long> enrolledIds = enrollmentRepository
                .findByCourseIdAndStatusWithStudent(course.getId(), EnrollmentStatus.ENROLLED)
                .stream()
                .map(e -> e.getStudent().getId())
                .collect(Collectors.toSet());

        Set<Long> seenStudentIds = new HashSet<>();
        List<AttendanceResponse> savedList = new ArrayList<>();

        for (BulkAttendanceRequest.StudentAttendanceEntry entry : request.records()) {
            if (!seenStudentIds.add(entry.studentId())) {
                throw new BadRequestException("Duplicate studentId in bulk attendance request: " + entry.studentId());
            }
            if (!enrolledIds.contains(entry.studentId())) {
                throw new BadRequestException("Student " + entry.studentId() + " is not actively enrolled in " + course.getCourseCode());
            }

            Attendance existing = attendanceRepository
                    .findByStudentIdAndCourseIdAndAttendanceDate(entry.studentId(), course.getId(), request.attendanceDate())
                    .orElse(null);

            if (existing != null) {
                if (!request.overwriteExisting()) {
                    throw new ConflictException("Attendance already exists for student " + entry.studentId()
                            + " on " + request.attendanceDate() + ". Set overwriteExisting=true to update.");
                }
                existing.setStatus(entry.status());
                existing.setRemarks(trimToNull(entry.remarks()));
                existing.setMarkedByFaculty(marker);
                savedList.add(toResponse(attendanceRepository.save(existing)));
            } else {
                Attendance a = new Attendance();
                a.setStudent(findStudentOrThrow(entry.studentId()));
                a.setCourse(course);
                a.setMarkedByFaculty(marker);
                a.setAttendanceDate(request.attendanceDate());
                a.setStatus(entry.status());
                a.setRemarks(trimToNull(entry.remarks()));
                savedList.add(toResponse(attendanceRepository.save(a)));
            }
        }

        auditLogService.record(
                findActor(principal.getId()),
                "ATTENDANCE_BULK_MARKED",
                "COURSE",
                String.valueOf(course.getId()),
                Map.of(
                        "courseCode", course.getCourseCode(),
                        "date", request.attendanceDate().toString(),
                        "count", savedList.size(),
                        "overwriteExisting", request.overwriteExisting()
                ),
                ipAddress
        );
        return savedList;
    }

    @Transactional
    public AttendanceResponse updateAttendance(Long id, AttendanceUpdateRequest request, EduCloudUserPrincipal principal, String ipAddress) {
        Attendance attendance = attendanceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance record not found with id: " + id));
        accessControlService.requireCanManageCourse(principal, attendance.getCourse().getId());

        attendance.setStatus(request.status());
        attendance.setRemarks(trimToNull(request.remarks()));
        Attendance saved = attendanceRepository.save(attendance);

        auditLogService.record(
                findActor(principal.getId()),
                "ATTENDANCE_UPDATED",
                "ATTENDANCE",
                String.valueOf(saved.getId()),
                Map.of("status", saved.getStatus().name()),
                ipAddress
        );
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> listByCourseAndDate(Long courseId, LocalDate date, EduCloudUserPrincipal principal) {
        accessControlService.requireCanManageCourse(principal, courseId);
        return attendanceRepository.findByCourseIdAndAttendanceDateOrderByStudentRegistrationNumberAsc(courseId, date)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> listByStudent(Long studentId, Long courseId) {
        findStudentOrThrow(studentId);
        return attendanceRepository.findByStudentIdOptionalCourse(studentId, courseId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> listByUserId(Long userId, Long courseId) {
        Student student = studentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for current user."));
        return listByStudent(student.getId(), courseId);
    }

    @Transactional(readOnly = true)
    public AttendanceSummaryResponse getSummaryByStudent(Long studentId, BigDecimal threshold) {
        Student student = findStudentOrThrow(studentId);
        BigDecimal effectiveThreshold = threshold != null ? threshold : DEFAULT_WARNING_THRESHOLD;

        List<AttendanceRepository.CourseAttendanceSummary> rows = attendanceRepository.summarizeByStudentId(studentId);
        long totalSessions = 0;
        long attendedSessions = 0;
        List<AttendanceSummaryResponse.CourseAttendanceItem> items = new ArrayList<>();

        for (AttendanceRepository.CourseAttendanceSummary r : rows) {
            long total = r.getTotalSessions() != null ? r.getTotalSessions() : 0L;
            long attended = r.getAttendedSessions() != null ? r.getAttendedSessions() : 0L;
            BigDecimal pct = calculatePercentage(attended, total);
            boolean low = total > 0 && pct.compareTo(effectiveThreshold) < 0;

            totalSessions += total;
            attendedSessions += attended;

            items.add(new AttendanceSummaryResponse.CourseAttendanceItem(
                    r.getCourseId(),
                    r.getCourseCode(),
                    r.getCourseName(),
                    total,
                    attended,
                    pct,
                    low
            ));
        }

        BigDecimal overall = calculatePercentage(attendedSessions, totalSessions);
        boolean hasWarning = items.stream().anyMatch(AttendanceSummaryResponse.CourseAttendanceItem::lowAttendanceWarning);

        return new AttendanceSummaryResponse(
                student.getId(),
                student.getRegistrationNumber(),
                student.getUser().getFullName(),
                totalSessions,
                attendedSessions,
                overall,
                hasWarning,
                effectiveThreshold,
                items
        );
    }

    @Transactional(readOnly = true)
    public AttendanceSummaryResponse getSummaryByUserId(Long userId, BigDecimal threshold) {
        Student student = studentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for current user."));
        return getSummaryByStudent(student.getId(), threshold);
    }

    @Transactional(readOnly = true)
    public List<LowAttendanceWarningResponse> listWarnings(BigDecimal threshold, EduCloudUserPrincipal principal) {
        BigDecimal effectiveThreshold = threshold != null ? threshold : DEFAULT_WARNING_THRESHOLD;
        Set<Long> allowedCourseIds = null;

        if (!accessControlService.isAdmin(principal)) {
            Faculty faculty = facultyRepository.findByUserId(principal.getId()).orElse(null);
            if (faculty == null) {
                return List.of();
            }
            allowedCourseIds = facultyCourseRepository.findByFacultyIdWithCourse(faculty.getId()).stream()
                    .map(fc -> fc.getCourse().getId())
                    .collect(Collectors.toSet());
        }

        List<LowAttendanceWarningResponse> warnings = new ArrayList<>();
        for (Student student : studentRepository.findAll()) {
            for (AttendanceRepository.CourseAttendanceSummary r : attendanceRepository.summarizeByStudentId(student.getId())) {
                if (allowedCourseIds != null && !allowedCourseIds.contains(r.getCourseId())) {
                    continue;
                }
                long total = r.getTotalSessions() != null ? r.getTotalSessions() : 0L;
                long attended = r.getAttendedSessions() != null ? r.getAttendedSessions() : 0L;
                BigDecimal pct = calculatePercentage(attended, total);
                if (total > 0 && pct.compareTo(effectiveThreshold) < 0) {
                    warnings.add(new LowAttendanceWarningResponse(
                            student.getId(),
                            student.getRegistrationNumber(),
                            student.getUser().getFullName(),
                            student.getDepartment().getCode(),
                            r.getCourseId(),
                            r.getCourseCode(),
                            r.getCourseName(),
                            total,
                            attended,
                            pct
                    ));
                }
            }
        }
        return warnings;
    }

    public static BigDecimal calculatePercentage(long attended, long total) {
        if (total <= 0) {
            return new BigDecimal("0.00");
        }
        return BigDecimal.valueOf(attended)
                .multiply(HUNDRED)
                .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
    }

    private void requireEnrolled(Long studentId, Long courseId) {
        boolean enrolled = enrollmentRepository.findByStudentIdWithCourse(studentId).stream()
                .map(Enrollment::getCourse)
                .anyMatch(c -> c.getId().equals(courseId));
        if (!enrolled) {
            throw new BadRequestException("Student is not enrolled in this course.");
        }
    }

    private AttendanceResponse toResponse(Attendance a) {
        return new AttendanceResponse(
                a.getId(),
                a.getStudent().getId(),
                a.getStudent().getRegistrationNumber(),
                a.getStudent().getUser().getFullName(),
                a.getCourse().getId(),
                a.getCourse().getCourseCode(),
                a.getCourse().getCourseName(),
                a.getAttendanceDate(),
                a.getStatus(),
                a.getRemarks(),
                a.getMarkedByFaculty() != null ? a.getMarkedByFaculty().getId() : null,
                a.getMarkedByFaculty() != null ? a.getMarkedByFaculty().getUser().getFullName() : null,
                a.getUpdatedAt()
        );
    }

    private Student findStudentOrThrow(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + id));
    }

    private Course findCourseOrThrow(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id: " + id));
    }

    private User findActor(Long actorUserId) {
        return actorUserId == null ? null : userRepository.findById(actorUserId).orElse(null);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
