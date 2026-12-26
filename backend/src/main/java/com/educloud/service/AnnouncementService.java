package com.educloud.service;

import com.educloud.audit.AuditLogService;
import com.educloud.dto.announcement.AnnouncementRequest;
import com.educloud.dto.announcement.AnnouncementResponse;
import com.educloud.entity.Announcement;
import com.educloud.entity.Course;
import com.educloud.entity.Department;
import com.educloud.entity.Faculty;
import com.educloud.entity.Student;
import com.educloud.entity.User;
import com.educloud.entity.enums.AnnouncementPriority;
import com.educloud.entity.enums.AnnouncementScope;
import com.educloud.exception.BadRequestException;
import com.educloud.exception.ForbiddenOperationException;
import com.educloud.exception.ResourceNotFoundException;
import com.educloud.repository.AnnouncementRepository;
import com.educloud.repository.CourseRepository;
import com.educloud.repository.DepartmentRepository;
import com.educloud.repository.EnrollmentRepository;
import com.educloud.repository.FacultyCourseRepository;
import com.educloud.repository.FacultyRepository;
import com.educloud.repository.StudentRepository;
import com.educloud.repository.UserRepository;
import com.educloud.security.AccessControlService;
import com.educloud.security.EduCloudUserPrincipal;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class AnnouncementService {

    private final AnnouncementRepository announcementRepository;
    private final DepartmentRepository departmentRepository;
    private final CourseRepository courseRepository;
    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final FacultyCourseRepository facultyCourseRepository;
    private final UserRepository userRepository;
    private final AccessControlService accessControlService;
    private final AuditLogService auditLogService;

    public AnnouncementService(AnnouncementRepository announcementRepository,
                               DepartmentRepository departmentRepository,
                               CourseRepository courseRepository,
                               StudentRepository studentRepository,
                               FacultyRepository facultyRepository,
                               EnrollmentRepository enrollmentRepository,
                               FacultyCourseRepository facultyCourseRepository,
                               UserRepository userRepository,
                               AccessControlService accessControlService,
                               AuditLogService auditLogService) {
        this.announcementRepository = announcementRepository;
        this.departmentRepository = departmentRepository;
        this.courseRepository = courseRepository;
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.facultyCourseRepository = facultyCourseRepository;
        this.userRepository = userRepository;
        this.accessControlService = accessControlService;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<AnnouncementResponse> listVisible(EduCloudUserPrincipal principal) {
        if (accessControlService.isAdmin(principal)) {
            return announcementRepository
                    .findByActiveTrueOrderByPublishedAtDesc(PageRequest.of(0, 100))
                    .getContent()
                    .stream()
                    .map(this::toResponse)
                    .toList();
        }

        Long departmentId = null;
        List<Long> courseIds = List.of(-1L); // Safe sentinel so JPQL IN (...) never receives an empty collection.

        if (accessControlService.isFaculty(principal)) {
            Faculty faculty = facultyRepository.findByUserId(principal.getId()).orElse(null);
            if (faculty != null) {
                departmentId = faculty.getDepartment().getId();
                List<Long> assigned = facultyCourseRepository.findByFacultyIdWithCourse(faculty.getId()).stream()
                        .map(fc -> fc.getCourse().getId())
                        .toList();
                if (!assigned.isEmpty()) {
                    courseIds = assigned;
                }
            }
        } else if (accessControlService.isStudent(principal)) {
            Student student = studentRepository.findByUserId(principal.getId()).orElse(null);
            if (student != null) {
                departmentId = student.getDepartment().getId();
                List<Long> enrolled = enrollmentRepository.findByStudentIdWithCourse(student.getId()).stream()
                        .map(e -> e.getCourse().getId())
                        .toList();
                if (!enrolled.isEmpty()) {
                    courseIds = enrolled;
                }
            }
        }

        Instant now = Instant.now();
        return announcementRepository.findVisibleAnnouncements(departmentId, courseIds).stream()
                .filter(a -> a.getExpiresAt() == null || a.getExpiresAt().isAfter(now))
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public AnnouncementResponse create(AnnouncementRequest request, EduCloudUserPrincipal principal, String ipAddress) {
        AnnouncementScope scope = request.scope();
        boolean isAdmin = accessControlService.isAdmin(principal);

        if (!isAdmin && scope != AnnouncementScope.COURSE) {
            throw new ForbiddenOperationException("Faculty members can only publish course-scoped announcements.");
        }

        Department department = null;
        Course course = null;

        switch (scope) {
            case INSTITUTION -> {
                // No target department/course required.
            }
            case DEPARTMENT -> {
                if (request.departmentId() == null) {
                    throw new BadRequestException("departmentId is required for DEPARTMENT-scoped announcements.");
                }
                department = departmentRepository.findById(request.departmentId())
                        .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + request.departmentId()));
            }
            case COURSE -> {
                if (request.courseId() == null) {
                    throw new BadRequestException("courseId is required for COURSE-scoped announcements.");
                }
                accessControlService.requireCanManageCourse(principal, request.courseId());
                course = courseRepository.findById(request.courseId())
                        .orElseThrow(() -> new ResourceNotFoundException("Course not found with id: " + request.courseId()));
            }
        }

        User author = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        Announcement a = new Announcement();
        a.setTitle(request.title().trim());
        a.setContent(request.content().trim());
        a.setScope(scope);
        a.setPriority(request.priority() != null ? request.priority() : AnnouncementPriority.NORMAL);
        a.setDepartment(department);
        a.setCourse(course);
        a.setCreatedByUser(author);
        a.setExpiresAt(request.expiresAt());
        a.setActive(true);

        Announcement saved = announcementRepository.save(a);
        auditLogService.record(
                author,
                "ANNOUNCEMENT_CREATED",
                "ANNOUNCEMENT",
                String.valueOf(saved.getId()),
                Map.of("scope", scope.name(), "title", saved.getTitle()),
                ipAddress
        );
        return toResponse(saved);
    }

    @Transactional
    public void deactivate(Long id, EduCloudUserPrincipal principal, String ipAddress) {
        Announcement a = announcementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement not found with id: " + id));
        if (!accessControlService.isAdmin(principal) && !a.getCreatedByUser().getId().equals(principal.getId())) {
            throw new ForbiddenOperationException("You can only remove announcements you published.");
        }
        a.setActive(false);
        announcementRepository.save(a);

        auditLogService.record(
                userRepository.findById(principal.getId()).orElse(null),
                "ANNOUNCEMENT_DEACTIVATED",
                "ANNOUNCEMENT",
                String.valueOf(id),
                Map.of("title", a.getTitle()),
                ipAddress
        );
    }

    private AnnouncementResponse toResponse(Announcement a) {
        return new AnnouncementResponse(
                a.getId(),
                a.getTitle(),
                a.getContent(),
                a.getScope(),
                a.getPriority(),
                a.getDepartment() != null ? a.getDepartment().getId() : null,
                a.getDepartment() != null ? a.getDepartment().getCode() : null,
                a.getCourse() != null ? a.getCourse().getId() : null,
                a.getCourse() != null ? a.getCourse().getCourseCode() : null,
                a.getCreatedByUser().getId(),
                a.getCreatedByUser().getFullName(),
                a.getPublishedAt(),
                a.getExpiresAt(),
                a.isActive()
        );
    }
}
