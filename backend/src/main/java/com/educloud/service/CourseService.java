package com.educloud.service;

import com.educloud.audit.AuditLogService;
import com.educloud.dto.common.PageResponse;
import com.educloud.dto.course.CourseRequest;
import com.educloud.dto.course.CourseResponse;
import com.educloud.entity.Course;
import com.educloud.entity.Department;
import com.educloud.entity.User;
import com.educloud.entity.enums.EnrollmentStatus;
import com.educloud.exception.BadRequestException;
import com.educloud.exception.ConflictException;
import com.educloud.exception.ResourceNotFoundException;
import com.educloud.mapper.CourseMapper;
import com.educloud.repository.CourseRepository;
import com.educloud.repository.DepartmentRepository;
import com.educloud.repository.EnrollmentRepository;
import com.educloud.repository.FacultyCourseRepository;
import com.educloud.repository.UserRepository;
import com.educloud.util.PaginationUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class CourseService {

    private static final Map<String, String> ALLOWED_SORT_FIELDS = Map.of(
            "id", "id",
            "courseCode", "courseCode",
            "courseName", "courseName",
            "credits", "credits",
            "department", "department.name",
            "semester", "semester",
            "active", "active",
            "createdAt", "createdAt"
    );

    private final CourseRepository courseRepository;
    private final DepartmentRepository departmentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final FacultyCourseRepository facultyCourseRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public CourseService(CourseRepository courseRepository,
                         DepartmentRepository departmentRepository,
                         EnrollmentRepository enrollmentRepository,
                         FacultyCourseRepository facultyCourseRepository,
                         UserRepository userRepository,
                         AuditLogService auditLogService) {
        this.courseRepository = courseRepository;
        this.departmentRepository = departmentRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.facultyCourseRepository = facultyCourseRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public PageResponse<CourseResponse> searchCourses(Long departmentId, Integer semester, Boolean active,
                                                      String search, int page, int size,
                                                      String sortBy, String sortDir) {
        Pageable pageable = PaginationUtil.toPageable(
                page, size, sortBy, sortDir, ALLOWED_SORT_FIELDS, "courseCode"
        );
        Page<Course> result = courseRepository.searchCourses(
                departmentId, semester, active, PaginationUtil.normalizeSearch(search), pageable
        );
        return PageResponse.from(result, this::toEnrichedResponse);
    }

    @Transactional(readOnly = true)
    public CourseResponse getCourse(Long id) {
        return toEnrichedResponse(findOrThrow(id));
    }

    @Transactional
    public CourseResponse createCourse(CourseRequest request, Long actorUserId, String ipAddress) {
        String normalizedCode = request.courseCode().trim().toUpperCase();
        if (courseRepository.existsByCourseCodeIgnoreCase(normalizedCode)) {
            throw new ConflictException("Course code already exists: " + normalizedCode);
        }

        Department department = findDepartmentOrThrow(request.departmentId());
        if (!department.isActive()) {
            throw new BadRequestException("Cannot create a course under an inactive department.");
        }

        Course course = new Course();
        course.setCourseCode(normalizedCode);
        course.setCourseName(request.courseName().trim());
        course.setDescription(trimToNull(request.description()));
        course.setCredits(request.credits());
        course.setDepartment(department);
        course.setSemester(request.semester());
        course.setActive(request.active() == null || request.active());

        Course saved = courseRepository.save(course);
        auditLogService.record(
                findActor(actorUserId),
                "COURSE_CREATED",
                "COURSE",
                String.valueOf(saved.getId()),
                Map.of("courseCode", saved.getCourseCode(), "departmentCode", department.getCode()),
                ipAddress
        );
        return toEnrichedResponse(saved);
    }

    @Transactional
    public CourseResponse updateCourse(Long id, CourseRequest request, Long actorUserId, String ipAddress) {
        Course course = findOrThrow(id);
        String normalizedCode = request.courseCode().trim().toUpperCase();

        if (!course.getCourseCode().equalsIgnoreCase(normalizedCode)
                && courseRepository.existsByCourseCodeIgnoreCase(normalizedCode)) {
            throw new ConflictException("Course code already exists: " + normalizedCode);
        }

        Department department = findDepartmentOrThrow(request.departmentId());
        if (!department.isActive() && !department.getId().equals(course.getDepartment().getId())) {
            throw new BadRequestException("Cannot move course to an inactive department.");
        }

        course.setCourseCode(normalizedCode);
        course.setCourseName(request.courseName().trim());
        course.setDescription(trimToNull(request.description()));
        course.setCredits(request.credits());
        course.setDepartment(department);
        course.setSemester(request.semester());
        if (request.active() != null) {
            course.setActive(request.active());
        }

        Course saved = courseRepository.save(course);
        auditLogService.record(
                findActor(actorUserId),
                "COURSE_UPDATED",
                "COURSE",
                String.valueOf(saved.getId()),
                Map.of("courseCode", saved.getCourseCode(), "active", saved.isActive()),
                ipAddress
        );
        return toEnrichedResponse(saved);
    }

    @Transactional
    public void deactivateCourse(Long id, Long actorUserId, String ipAddress) {
        Course course = findOrThrow(id);
        course.setActive(false);
        courseRepository.save(course);

        auditLogService.record(
                findActor(actorUserId),
                "COURSE_DEACTIVATED",
                "COURSE",
                String.valueOf(course.getId()),
                Map.of("courseCode", course.getCourseCode()),
                ipAddress
        );
    }

    private CourseResponse toEnrichedResponse(Course course) {
        long enrolledCount = enrollmentRepository.countByCourseIdAndStatus(course.getId(), EnrollmentStatus.ENROLLED);
        return CourseMapper.toResponse(course, enrolledCount, facultyCourseRepository.findByCourseIdWithFaculty(course.getId()));
    }

    private Course findOrThrow(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id: " + id));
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
