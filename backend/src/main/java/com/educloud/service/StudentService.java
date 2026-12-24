package com.educloud.service;

import com.educloud.audit.AuditLogService;
import com.educloud.dto.common.PageResponse;
import com.educloud.dto.student.StudentCreateRequest;
import com.educloud.dto.student.StudentResponse;
import com.educloud.dto.student.StudentSelfProfileUpdateRequest;
import com.educloud.dto.student.StudentUpdateRequest;
import com.educloud.entity.Department;
import com.educloud.entity.Role;
import com.educloud.entity.Student;
import com.educloud.entity.User;
import com.educloud.entity.enums.RoleName;
import com.educloud.entity.enums.StudentStatus;
import com.educloud.exception.BadRequestException;
import com.educloud.exception.ConflictException;
import com.educloud.exception.ResourceNotFoundException;
import com.educloud.mapper.StudentMapper;
import com.educloud.repository.DepartmentRepository;
import com.educloud.repository.RefreshTokenRepository;
import com.educloud.repository.RoleRepository;
import com.educloud.repository.StudentRepository;
import com.educloud.repository.UserRepository;
import com.educloud.util.PaginationUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

@Service
public class StudentService {

    private static final Map<String, String> ALLOWED_SORT_FIELDS = Map.of(
            "id", "id",
            "registrationNumber", "registrationNumber",
            "fullName", "user.fullName",
            "email", "user.email",
            "department", "department.name",
            "semester", "semester",
            "status", "status",
            "enrollmentDate", "enrollmentDate",
            "createdAt", "createdAt"
    );

    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final DepartmentRepository departmentRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    public StudentService(StudentRepository studentRepository,
                          UserRepository userRepository,
                          RoleRepository roleRepository,
                          DepartmentRepository departmentRepository,
                          RefreshTokenRepository refreshTokenRepository,
                          PasswordEncoder passwordEncoder,
                          AuditLogService auditLogService) {
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.departmentRepository = departmentRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public PageResponse<StudentResponse> searchStudents(Long departmentId, Integer semester, StudentStatus status,
                                                        String search, int page, int size,
                                                        String sortBy, String sortDir) {
        Pageable pageable = PaginationUtil.toPageable(
                page, size, sortBy, sortDir, ALLOWED_SORT_FIELDS, "user.fullName"
        );
        Page<Student> result = studentRepository.searchStudents(
                departmentId, semester, status, PaginationUtil.normalizeSearch(search), pageable
        );
        return PageResponse.from(result, StudentMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public StudentResponse getStudent(Long id) {
        return StudentMapper.toResponse(findOrThrow(id));
    }

    @Transactional(readOnly = true)
    public StudentResponse getByUserId(Long userId) {
        Student student = studentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for current user."));
        return StudentMapper.toResponse(student);
    }

    @Transactional
    public StudentResponse createStudent(StudentCreateRequest request, Long actorUserId, String ipAddress) {
        String normalizedEmail = request.email().trim().toLowerCase();
        String normalizedRegNo = request.registrationNumber().trim().toUpperCase();

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("A user with this email already exists: " + normalizedEmail);
        }
        if (studentRepository.existsByRegistrationNumberIgnoreCase(normalizedRegNo)) {
            throw new ConflictException("Registration number already exists: " + normalizedRegNo);
        }

        Department department = findDepartmentOrThrow(request.departmentId());
        if (!department.isActive()) {
            throw new BadRequestException("Cannot assign student to an inactive department.");
        }

        Role studentRole = roleRepository.findByName(RoleName.ROLE_STUDENT)
                .orElseThrow(() -> new IllegalStateException("ROLE_STUDENT is not seeded in the database."));

        User user = new User(
                normalizedEmail,
                passwordEncoder.encode(request.initialPassword()),
                request.fullName().trim()
        );
        user.setPhone(trimToNull(request.phone()));
        user.setActive(true);
        user.setRoles(Set.of(studentRole));
        User savedUser = userRepository.save(user);

        Student student = new Student();
        student.setUser(savedUser);
        student.setRegistrationNumber(normalizedRegNo);
        student.setDepartment(department);
        student.setSemester(request.semester());
        student.setAcademicYear(request.academicYear().trim());
        student.setEnrollmentDate(request.enrollmentDate());
        student.setDateOfBirth(request.dateOfBirth());
        student.setAddress(trimToNull(request.address()));
        student.setGuardianName(trimToNull(request.guardianName()));
        student.setGuardianPhone(trimToNull(request.guardianPhone()));
        student.setStatus(StudentStatus.ACTIVE);

        Student saved = studentRepository.save(student);
        auditLogService.record(
                findActor(actorUserId),
                "STUDENT_CREATED",
                "STUDENT",
                String.valueOf(saved.getId()),
                Map.of("registrationNumber", saved.getRegistrationNumber(), "departmentCode", department.getCode()),
                ipAddress
        );
        return StudentMapper.toResponse(saved);
    }

    @Transactional
    public StudentResponse updateStudent(Long id, StudentUpdateRequest request, Long actorUserId, String ipAddress) {
        Student student = findOrThrow(id);
        Department department = findDepartmentOrThrow(request.departmentId());
        if (!department.isActive() && !department.getId().equals(student.getDepartment().getId())) {
            throw new BadRequestException("Cannot move student to an inactive department.");
        }

        User user = student.getUser();
        user.setFullName(request.fullName().trim());
        user.setPhone(trimToNull(request.phone()));

        boolean loginAllowed = request.status() != StudentStatus.INACTIVE
                && request.status() != StudentStatus.SUSPENDED;
        user.setActive(loginAllowed);
        userRepository.save(user);

        if (!loginAllowed) {
            refreshTokenRepository.revokeAllActiveByUserId(user.getId(), Instant.now());
        }

        student.setDepartment(department);
        student.setSemester(request.semester());
        student.setAcademicYear(request.academicYear().trim());
        student.setDateOfBirth(request.dateOfBirth());
        student.setAddress(trimToNull(request.address()));
        student.setGuardianName(trimToNull(request.guardianName()));
        student.setGuardianPhone(trimToNull(request.guardianPhone()));
        student.setStatus(request.status());

        Student saved = studentRepository.save(student);
        auditLogService.record(
                findActor(actorUserId),
                "STUDENT_UPDATED",
                "STUDENT",
                String.valueOf(saved.getId()),
                Map.of("registrationNumber", saved.getRegistrationNumber(), "status", saved.getStatus().name()),
                ipAddress
        );
        return StudentMapper.toResponse(saved);
    }

    @Transactional
    public StudentResponse updateSelfProfile(Long userId, StudentSelfProfileUpdateRequest request, String ipAddress) {
        Student student = studentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for current user."));

        User user = student.getUser();
        user.setPhone(trimToNull(request.phone()));
        userRepository.save(user);

        student.setAddress(trimToNull(request.address()));
        student.setGuardianName(trimToNull(request.guardianName()));
        student.setGuardianPhone(trimToNull(request.guardianPhone()));

        Student saved = studentRepository.save(student);
        auditLogService.record(
                user,
                "STUDENT_PROFILE_SELF_UPDATED",
                "STUDENT",
                String.valueOf(saved.getId()),
                Map.of("registrationNumber", saved.getRegistrationNumber()),
                ipAddress
        );
        return StudentMapper.toResponse(saved);
    }

    @Transactional
    public void deactivateStudent(Long id, Long actorUserId, String ipAddress) {
        Student student = findOrThrow(id);
        student.setStatus(StudentStatus.INACTIVE);
        studentRepository.save(student);

        User user = student.getUser();
        user.setActive(false);
        userRepository.save(user);
        refreshTokenRepository.revokeAllActiveByUserId(user.getId(), Instant.now());

        auditLogService.record(
                findActor(actorUserId),
                "STUDENT_DEACTIVATED",
                "STUDENT",
                String.valueOf(student.getId()),
                Map.of("registrationNumber", student.getRegistrationNumber()),
                ipAddress
        );
    }

    private Student findOrThrow(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + id));
    }

    private Department findDepartmentOrThrow(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + id));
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
