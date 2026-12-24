package com.educloud.security;

import com.educloud.entity.Faculty;
import com.educloud.entity.Student;
import com.educloud.entity.enums.RoleName;
import com.educloud.exception.ForbiddenOperationException;
import com.educloud.repository.EnrollmentRepository;
import com.educloud.repository.FacultyCourseRepository;
import com.educloud.repository.FacultyRepository;
import com.educloud.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Centralized RBAC + resource-ownership checks preventing IDOR vulnerabilities
 * across students, faculty, and course management endpoints.
 */
@Service
public class AccessControlService {

    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final FacultyCourseRepository facultyCourseRepository;
    private final EnrollmentRepository enrollmentRepository;

    public AccessControlService(StudentRepository studentRepository,
                                FacultyRepository facultyRepository,
                                FacultyCourseRepository facultyCourseRepository,
                                EnrollmentRepository enrollmentRepository) {
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.facultyCourseRepository = facultyCourseRepository;
        this.enrollmentRepository = enrollmentRepository;
    }

    public boolean isAdmin(EduCloudUserPrincipal principal) {
        return hasRole(principal, RoleName.ROLE_ADMIN);
    }

    public boolean isFaculty(EduCloudUserPrincipal principal) {
        return hasRole(principal, RoleName.ROLE_FACULTY);
    }

    public boolean isStudent(EduCloudUserPrincipal principal) {
        return hasRole(principal, RoleName.ROLE_STUDENT);
    }

    private boolean hasRole(EduCloudUserPrincipal principal, RoleName role) {
        return principal != null && principal.getRoleNames().contains(role.name());
    }

    @Transactional(readOnly = true)
    public void requireCanViewStudent(EduCloudUserPrincipal principal, Long studentId) {
        if (isAdmin(principal)) {
            return;
        }
        if (isStudent(principal)) {
            Student self = studentRepository.findByUserId(principal.getId()).orElse(null);
            if (self != null && self.getId().equals(studentId)) {
                return;
            }
            throw new ForbiddenOperationException("You are only permitted to access your own student record.");
        }
        if (isFaculty(principal)) {
            Faculty faculty = facultyRepository.findByUserId(principal.getId()).orElse(null);
            if (faculty != null && enrollmentRepository.isStudentTaughtByFaculty(studentId, faculty.getId())) {
                return;
            }
            throw new ForbiddenOperationException("You can only view students enrolled in your assigned courses.");
        }
        throw new ForbiddenOperationException("Access denied.");
    }

    @Transactional(readOnly = true)
    public void requireCanViewFaculty(EduCloudUserPrincipal principal, Long facultyId) {
        if (isAdmin(principal)) {
            return;
        }
        if (isFaculty(principal)) {
            Faculty self = facultyRepository.findByUserId(principal.getId()).orElse(null);
            if (self != null && self.getId().equals(facultyId)) {
                return;
            }
        }
        throw new ForbiddenOperationException("You are not authorized to access this faculty record.");
    }

    @Transactional(readOnly = true)
    public void requireCanManageCourse(EduCloudUserPrincipal principal, Long courseId) {
        if (isAdmin(principal)) {
            return;
        }
        if (isFaculty(principal)) {
            Faculty faculty = facultyRepository.findByUserId(principal.getId()).orElse(null);
            if (faculty != null && facultyCourseRepository.existsByFacultyIdAndCourseId(faculty.getId(), courseId)) {
                return;
            }
        }
        throw new ForbiddenOperationException("You are not authorized to manage this course.");
    }
}
