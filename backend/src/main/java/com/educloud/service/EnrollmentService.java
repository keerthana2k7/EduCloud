package com.educloud.service;

import com.educloud.audit.AuditLogService;
import com.educloud.dto.enrollment.EnrollmentCreateRequest;
import com.educloud.dto.enrollment.EnrollmentResponse;
import com.educloud.entity.Course;
import com.educloud.entity.Enrollment;
import com.educloud.entity.Student;
import com.educloud.entity.User;
import com.educloud.entity.enums.EnrollmentStatus;
import com.educloud.entity.enums.StudentStatus;
import com.educloud.exception.BadRequestException;
import com.educloud.exception.ConflictException;
import com.educloud.exception.ResourceNotFoundException;
import com.educloud.repository.CourseRepository;
import com.educloud.repository.EnrollmentRepository;
import com.educloud.repository.StudentRepository;
import com.educloud.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public EnrollmentService(EnrollmentRepository enrollmentRepository,
                             StudentRepository studentRepository,
                             CourseRepository courseRepository,
                             UserRepository userRepository,
                             AuditLogService auditLogService) {
        this.enrollmentRepository = enrollmentRepository;
        this.studentRepository = studentRepository;
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<EnrollmentResponse> listByStudent(Long studentId) {
        if (!studentRepository.existsById(studentId)) {
            throw new ResourceNotFoundException("Student not found with id: " + studentId);
        }
        return enrollmentRepository.findByStudentIdWithCourse(studentId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EnrollmentResponse> listByUserId(Long userId) {
        Student student = studentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for current user."));
        return enrollmentRepository.findByStudentIdWithCourse(student.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EnrollmentResponse> listActiveByCourse(Long courseId) {
        if (!courseRepository.existsById(courseId)) {
            throw new ResourceNotFoundException("Course not found with id: " + courseId);
        }
        return enrollmentRepository.findByCourseIdAndStatusWithStudent(courseId, EnrollmentStatus.ENROLLED).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public EnrollmentResponse enroll(EnrollmentCreateRequest request, Long actorUserId, String ipAddress) {
        Student student = studentRepository.findById(request.studentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + request.studentId()));
        if (student.getStatus() != StudentStatus.ACTIVE) {
            throw new BadRequestException("Cannot enroll an inactive or suspended student.");
        }

        Course course = courseRepository.findById(request.courseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id: " + request.courseId()));
        if (!course.isActive()) {
            throw new BadRequestException("Cannot enroll into an inactive course.");
        }

        String academicYear = request.academicYear().trim();
        if (enrollmentRepository.existsByStudentIdAndCourseIdAndAcademicYear(student.getId(), course.getId(), academicYear)) {
            throw new ConflictException("Student is already enrolled in " + course.getCourseCode() + " for " + academicYear);
        }

        Enrollment enrollment = new Enrollment();
        enrollment.setStudent(student);
        enrollment.setCourse(course);
        enrollment.setAcademicYear(academicYear);
        enrollment.setEnrolledOn(request.enrolledOn() != null ? request.enrolledOn() : LocalDate.now());
        enrollment.setStatus(EnrollmentStatus.ENROLLED);

        Enrollment saved = enrollmentRepository.save(enrollment);
        auditLogService.record(
                findActor(actorUserId),
                "ENROLLMENT_CREATED",
                "ENROLLMENT",
                String.valueOf(saved.getId()),
                Map.of(
                        "registrationNumber", student.getRegistrationNumber(),
                        "courseCode", course.getCourseCode(),
                        "academicYear", academicYear
                ),
                ipAddress
        );
        return toResponse(saved);
    }

    @Transactional
    public EnrollmentResponse updateStatus(Long id, EnrollmentStatus status, Long actorUserId, String ipAddress) {
        Enrollment enrollment = enrollmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment not found with id: " + id));
        enrollment.setStatus(status);
        Enrollment saved = enrollmentRepository.save(enrollment);

        auditLogService.record(
                findActor(actorUserId),
                "ENROLLMENT_STATUS_UPDATED",
                "ENROLLMENT",
                String.valueOf(saved.getId()),
                Map.of("status", status.name()),
                ipAddress
        );
        return toResponse(saved);
    }

    @Transactional
    public void dropEnrollment(Long id, Long actorUserId, String ipAddress) {
        updateStatus(id, EnrollmentStatus.DROPPED, actorUserId, ipAddress);
    }

    private EnrollmentResponse toResponse(Enrollment e) {
        return new EnrollmentResponse(
                e.getId(),
                e.getStudent().getId(),
                e.getStudent().getRegistrationNumber(),
                e.getStudent().getUser().getFullName(),
                e.getCourse().getId(),
                e.getCourse().getCourseCode(),
                e.getCourse().getCourseName(),
                e.getCourse().getCredits(),
                e.getCourse().getSemester(),
                e.getCourse().getDepartment().getCode(),
                e.getAcademicYear(),
                e.getEnrolledOn(),
                e.getStatus(),
                e.getCreatedAt()
        );
    }

    private User findActor(Long actorUserId) {
        return actorUserId == null ? null : userRepository.findById(actorUserId).orElse(null);
    }
}
