package com.educloud.service;

import com.educloud.audit.AuditLogService;
import com.educloud.dto.common.PageResponse;
import com.educloud.dto.faculty.AssignCourseRequest;
import com.educloud.dto.faculty.FacultyCourseAssignmentResponse;
import com.educloud.dto.faculty.FacultyCreateRequest;
import com.educloud.dto.faculty.FacultyResponse;
import com.educloud.dto.faculty.FacultyUpdateRequest;
import com.educloud.entity.Course;
import com.educloud.entity.Department;
import com.educloud.entity.Faculty;
import com.educloud.entity.FacultyCourse;
import com.educloud.entity.Role;
import com.educloud.entity.User;
import com.educloud.entity.enums.FacultyStatus;
import com.educloud.entity.enums.RoleName;
import com.educloud.exception.BadRequestException;
import com.educloud.exception.ConflictException;
import com.educloud.exception.ResourceNotFoundException;
import com.educloud.mapper.FacultyMapper;
import com.educloud.repository.CourseRepository;
import com.educloud.repository.DepartmentRepository;
import com.educloud.repository.FacultyCourseRepository;
import com.educloud.repository.FacultyRepository;
import com.educloud.repository.RefreshTokenRepository;
import com.educloud.repository.RoleRepository;
import com.educloud.repository.UserRepository;
import com.educloud.util.PaginationUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class FacultyService {

    private static final Map<String, String> ALLOWED_SORT_FIELDS = Map.of(
            "id", "id",
            "employeeCode", "employeeCode",
            "fullName", "user.fullName",
            "email", "user.email",
            "department", "department.name",
            "designation", "designation",
            "status", "status",
            "joiningDate", "joiningDate",
            "createdAt", "createdAt"
    );

    private final FacultyRepository facultyRepository;
    private final FacultyCourseRepository facultyCourseRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final DepartmentRepository departmentRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    public FacultyService(FacultyRepository facultyRepository,
                          FacultyCourseRepository facultyCourseRepository,
                          CourseRepository courseRepository,
                          UserRepository userRepository,
                          RoleRepository roleRepository,
                          DepartmentRepository departmentRepository,
                          RefreshTokenRepository refreshTokenRepository,
                          PasswordEncoder passwordEncoder,
                          AuditLogService auditLogService) {
        this.facultyRepository = facultyRepository;
        this.facultyCourseRepository = facultyCourseRepository;
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.departmentRepository = departmentRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public PageResponse<FacultyResponse> searchFaculty(Long departmentId, FacultyStatus status, String search,
                                                       int page, int size, String sortBy, String sortDir) {
        Pageable pageable = PaginationUtil.toPageable(
                page, size, sortBy, sortDir, ALLOWED_SORT_FIELDS, "user.fullName"
        );
        Page<Faculty> result = facultyRepository.searchFaculty(
                departmentId, status, PaginationUtil.normalizeSearch(search), pageable
        );
        return PageResponse.from(result, FacultyMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public FacultyResponse getFaculty(Long id) {
        return FacultyMapper.toResponse(findOrThrow(id));
    }

    @Transactional(readOnly = true)
    public FacultyResponse getByUserId(Long userId) {
        Faculty faculty = facultyRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty profile not found for current user."));
        return FacultyMapper.toResponse(faculty);
    }

    @Transactional
    public FacultyResponse createFaculty(FacultyCreateRequest request, Long actorUserId, String ipAddress) {
        String normalizedEmail = request.email().trim().toLowerCase();
        String normalizedCode = request.employeeCode().trim().toUpperCase();

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("A user with this email already exists: " + normalizedEmail);
        }
        if (facultyRepository.existsByEmployeeCodeIgnoreCase(normalizedCode)) {
            throw new ConflictException("Employee code already exists: " + normalizedCode);
        }

        Department department = findDepartmentOrThrow(request.departmentId());
        if (!department.isActive()) {
            throw new BadRequestException("Cannot assign faculty to an inactive department.");
        }

        Role facultyRole = roleRepository.findByName(RoleName.ROLE_FACULTY)
                .orElseThrow(() -> new IllegalStateException("ROLE_FACULTY is not seeded in the database."));

        User user = new User(
                normalizedEmail,
                passwordEncoder.encode(request.initialPassword()),
                request.fullName().trim()
        );
        user.setPhone(trimToNull(request.phone()));
        user.setActive(true);
        user.setRoles(Set.of(facultyRole));
        User savedUser = userRepository.save(user);

        Faculty faculty = new Faculty();
        faculty.setUser(savedUser);
        faculty.setEmployeeCode(normalizedCode);
        faculty.setDepartment(department);
        faculty.setDesignation(request.designation().trim());
        faculty.setQualification(trimToNull(request.qualification()));
        faculty.setJoiningDate(request.joiningDate());
        faculty.setStatus(FacultyStatus.ACTIVE);

        Faculty saved = facultyRepository.save(faculty);
        auditLogService.record(
                findActor(actorUserId),
                "FACULTY_CREATED",
                "FACULTY",
                String.valueOf(saved.getId()),
                Map.of("employeeCode", saved.getEmployeeCode(), "departmentCode", department.getCode()),
                ipAddress
        );
        return FacultyMapper.toResponse(saved);
    }

    @Transactional
    public FacultyResponse updateFaculty(Long id, FacultyUpdateRequest request, Long actorUserId, String ipAddress) {
        Faculty faculty = findOrThrow(id);
        Department department = findDepartmentOrThrow(request.departmentId());
        if (!department.isActive() && !department.getId().equals(faculty.getDepartment().getId())) {
            throw new BadRequestException("Cannot move faculty to an inactive department.");
        }

        User user = faculty.getUser();
        user.setFullName(request.fullName().trim());
        user.setPhone(trimToNull(request.phone()));

        boolean loginAllowed = request.status() != FacultyStatus.INACTIVE;
        user.setActive(loginAllowed);
        userRepository.save(user);

        if (!loginAllowed) {
            refreshTokenRepository.revokeAllActiveByUserId(user.getId(), Instant.now());
        }

        faculty.setDepartment(department);
        faculty.setDesignation(request.designation().trim());
        faculty.setQualification(trimToNull(request.qualification()));
        faculty.setStatus(request.status());

        Faculty saved = facultyRepository.save(faculty);
        auditLogService.record(
                findActor(actorUserId),
                "FACULTY_UPDATED",
                "FACULTY",
                String.valueOf(saved.getId()),
                Map.of("employeeCode", saved.getEmployeeCode(), "status", saved.getStatus().name()),
                ipAddress
        );
        return FacultyMapper.toResponse(saved);
    }

    @Transactional
    public void deactivateFaculty(Long id, Long actorUserId, String ipAddress) {
        Faculty faculty = findOrThrow(id);
        faculty.setStatus(FacultyStatus.INACTIVE);
        facultyRepository.save(faculty);

        User user = faculty.getUser();
        user.setActive(false);
        userRepository.save(user);
        refreshTokenRepository.revokeAllActiveByUserId(user.getId(), Instant.now());

        auditLogService.record(
                findActor(actorUserId),
                "FACULTY_DEACTIVATED",
                "FACULTY",
                String.valueOf(faculty.getId()),
                Map.of("employeeCode", faculty.getEmployeeCode()),
                ipAddress
        );
    }

    @Transactional(readOnly = true)
    public List<FacultyCourseAssignmentResponse> listAssignedCourses(Long facultyId) {
        findOrThrow(facultyId);
        return facultyCourseRepository.findByFacultyIdWithCourse(facultyId).stream()
                .map(FacultyMapper::toAssignmentResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FacultyCourseAssignmentResponse> listAssignedCoursesByUserId(Long userId) {
        Faculty faculty = facultyRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty profile not found for current user."));
        return facultyCourseRepository.findByFacultyIdWithCourse(faculty.getId()).stream()
                .map(FacultyMapper::toAssignmentResponse)
                .toList();
    }

    @Transactional
    public FacultyCourseAssignmentResponse assignCourse(Long facultyId, AssignCourseRequest request,
                                                          Long actorUserId, String ipAddress) {
        Faculty faculty = findOrThrow(facultyId);
        if (faculty.getStatus() == FacultyStatus.INACTIVE) {
            throw new BadRequestException("Cannot assign courses to an inactive faculty member.");
        }

        Course course = courseRepository.findById(request.courseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id: " + request.courseId()));
        if (!course.isActive()) {
            throw new BadRequestException("Cannot assign an inactive course.");
        }

        String academicYear = request.academicYear().trim();
        if (facultyCourseRepository.existsByFacultyIdAndCourseIdAndAcademicYear(facultyId, course.getId(), academicYear)) {
            throw new ConflictException("Faculty member is already assigned to this course for academic year " + academicYear);
        }

        FacultyCourse saved = facultyCourseRepository.save(new FacultyCourse(faculty, course, academicYear));
        auditLogService.record(
                findActor(actorUserId),
                "FACULTY_COURSE_ASSIGNED",
                "FACULTY_COURSE",
                String.valueOf(saved.getId()),
                Map.of(
                        "employeeCode", faculty.getEmployeeCode(),
                        "courseCode", course.getCourseCode(),
                        "academicYear", academicYear
                ),
                ipAddress
        );
        return FacultyMapper.toAssignmentResponse(saved);
    }

    @Transactional
    public void unassignCourse(Long facultyId, Long assignmentId, Long actorUserId, String ipAddress) {
        FacultyCourse assignment = facultyCourseRepository.findById(assignmentId)
                .filter(fc -> fc.getFaculty().getId().equals(facultyId))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Course assignment not found with id " + assignmentId + " for faculty " + facultyId));

        facultyCourseRepository.delete(assignment);
        auditLogService.record(
                findActor(actorUserId),
                "FACULTY_COURSE_UNASSIGNED",
                "FACULTY_COURSE",
                String.valueOf(assignmentId),
                Map.of(
                        "employeeCode", assignment.getFaculty().getEmployeeCode(),
                        "courseCode", assignment.getCourse().getCourseCode(),
                        "academicYear", assignment.getAcademicYear()
                ),
                ipAddress
        );
    }

    private Faculty findOrThrow(Long id) {
        return facultyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty not found with id: " + id));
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
