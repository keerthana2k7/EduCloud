package com.educloud.service;

import com.educloud.audit.AuditLogService;
import com.educloud.dto.exam.ExaminationRequest;
import com.educloud.dto.exam.ExaminationResponse;
import com.educloud.entity.Course;
import com.educloud.entity.Examination;
import com.educloud.entity.User;
import com.educloud.exception.BadRequestException;
import com.educloud.exception.ResourceNotFoundException;
import com.educloud.repository.CourseRepository;
import com.educloud.repository.ExaminationRepository;
import com.educloud.repository.UserRepository;
import com.educloud.security.AccessControlService;
import com.educloud.security.EduCloudUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
public class ExaminationService {

    private final ExaminationRepository examinationRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final AccessControlService accessControlService;
    private final AuditLogService auditLogService;

    public ExaminationService(ExaminationRepository examinationRepository,
                              CourseRepository courseRepository,
                              UserRepository userRepository,
                              AccessControlService accessControlService,
                              AuditLogService auditLogService) {
        this.examinationRepository = examinationRepository;
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
        this.accessControlService = accessControlService;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<ExaminationResponse> listExaminations(Long courseId) {
        return examinationRepository.findByOptionalCourseId(courseId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ExaminationResponse getExamination(Long id) {
        return toResponse(findOrThrow(id));
    }

    @Transactional
    public ExaminationResponse createExamination(ExaminationRequest request, EduCloudUserPrincipal principal, String ipAddress) {
        accessControlService.requireCanManageCourse(principal, request.courseId());
        validateMarksBounds(request.maxMarks(), request.passingMarks());

        Course course = courseRepository.findById(request.courseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id: " + request.courseId()));

        Examination exam = new Examination();
        exam.setCourse(course);
        exam.setTitle(request.title().trim());
        exam.setExamType(request.examType());
        exam.setAcademicYear(request.academicYear().trim());
        exam.setExamDate(request.examDate());
        exam.setMaxMarks(request.maxMarks());
        exam.setPassingMarks(request.passingMarks());
        exam.setWeightagePercent(request.weightagePercent() != null
                ? request.weightagePercent()
                : new BigDecimal("100.00"));

        Examination saved = examinationRepository.save(exam);
        auditLogService.record(
                findActor(principal.getId()),
                "EXAMINATION_CREATED",
                "EXAMINATION",
                String.valueOf(saved.getId()),
                Map.of("courseCode", course.getCourseCode(), "title", saved.getTitle()),
                ipAddress
        );
        return toResponse(saved);
    }

    @Transactional
    public ExaminationResponse updateExamination(Long id, ExaminationRequest request, EduCloudUserPrincipal principal, String ipAddress) {
        Examination exam = findOrThrow(id);
        accessControlService.requireCanManageCourse(principal, exam.getCourse().getId());
        validateMarksBounds(request.maxMarks(), request.passingMarks());

        if (!exam.getCourse().getId().equals(request.courseId())) {
            accessControlService.requireCanManageCourse(principal, request.courseId());
            Course newCourse = courseRepository.findById(request.courseId())
                    .orElseThrow(() -> new ResourceNotFoundException("Course not found with id: " + request.courseId()));
            exam.setCourse(newCourse);
        }

        exam.setTitle(request.title().trim());
        exam.setExamType(request.examType());
        exam.setAcademicYear(request.academicYear().trim());
        exam.setExamDate(request.examDate());
        exam.setMaxMarks(request.maxMarks());
        exam.setPassingMarks(request.passingMarks());
        if (request.weightagePercent() != null) {
            exam.setWeightagePercent(request.weightagePercent());
        }

        Examination saved = examinationRepository.save(exam);
        auditLogService.record(
                findActor(principal.getId()),
                "EXAMINATION_UPDATED",
                "EXAMINATION",
                String.valueOf(saved.getId()),
                Map.of("title", saved.getTitle()),
                ipAddress
        );
        return toResponse(saved);
    }

    @Transactional
    public void deleteExamination(Long id, Long actorUserId, String ipAddress) {
        Examination exam = findOrThrow(id);
        examinationRepository.delete(exam);
        auditLogService.record(
                findActor(actorUserId),
                "EXAMINATION_DELETED",
                "EXAMINATION",
                String.valueOf(id),
                Map.of("title", exam.getTitle()),
                ipAddress
        );
    }

    private void validateMarksBounds(BigDecimal maxMarks, BigDecimal passingMarks) {
        if (passingMarks.compareTo(maxMarks) > 0) {
            throw new BadRequestException("Passing marks must not exceed maximum marks.");
        }
    }

    private ExaminationResponse toResponse(Examination e) {
        return new ExaminationResponse(
                e.getId(),
                e.getCourse().getId(),
                e.getCourse().getCourseCode(),
                e.getCourse().getCourseName(),
                e.getTitle(),
                e.getExamType(),
                e.getAcademicYear(),
                e.getExamDate(),
                e.getMaxMarks(),
                e.getPassingMarks(),
                e.getWeightagePercent(),
                e.getCreatedAt()
        );
    }

    private Examination findOrThrow(Long id) {
        return examinationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Examination not found with id: " + id));
    }

    private User findActor(Long actorUserId) {
        return actorUserId == null ? null : userRepository.findById(actorUserId).orElse(null);
    }
}
