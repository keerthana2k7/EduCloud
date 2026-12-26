package com.educloud.service;

import com.educloud.audit.AuditLogService;
import com.educloud.dto.mark.BulkMarkEntryRequest;
import com.educloud.dto.mark.MarkEntryRequest;
import com.educloud.dto.mark.MarkResponse;
import com.educloud.dto.mark.MarkUpdateRequest;
import com.educloud.dto.mark.StudentTranscriptResponse;
import com.educloud.entity.Course;
import com.educloud.entity.Examination;
import com.educloud.entity.Mark;
import com.educloud.entity.Student;
import com.educloud.entity.User;
import com.educloud.exception.BadRequestException;
import com.educloud.exception.ConflictException;
import com.educloud.exception.ResourceNotFoundException;
import com.educloud.repository.ExaminationRepository;
import com.educloud.repository.MarkRepository;
import com.educloud.repository.StudentRepository;
import com.educloud.repository.UserRepository;
import com.educloud.security.AccessControlService;
import com.educloud.security.EduCloudUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

@Service
public class MarkService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final MarkRepository markRepository;
    private final ExaminationRepository examinationRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final GradeCalculationService gradeCalculationService;
    private final AccessControlService accessControlService;
    private final AuditLogService auditLogService;

    public MarkService(MarkRepository markRepository,
                       ExaminationRepository examinationRepository,
                       StudentRepository studentRepository,
                       UserRepository userRepository,
                       GradeCalculationService gradeCalculationService,
                       AccessControlService accessControlService,
                       AuditLogService auditLogService) {
        this.markRepository = markRepository;
        this.examinationRepository = examinationRepository;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.gradeCalculationService = gradeCalculationService;
        this.accessControlService = accessControlService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public MarkResponse enterMark(MarkEntryRequest request, EduCloudUserPrincipal principal, String ipAddress) {
        Examination exam = findExamOrThrow(request.examinationId());
        accessControlService.requireCanManageCourse(principal, exam.getCourse().getId());
        validateMarksRange(request.marksObtained(), exam.getMaxMarks());

        Student student = findStudentOrThrow(request.studentId());
        if (markRepository.existsByExaminationIdAndStudentId(exam.getId(), student.getId())) {
            throw new ConflictException("Marks already entered for " + student.getRegistrationNumber()
                    + " in examination '" + exam.getTitle() + "'.");
        }

        User actor = findActor(principal.getId());
        Mark mark = new Mark();
        mark.setExamination(exam);
        mark.setStudent(student);
        mark.setMarksObtained(request.marksObtained());
        applyComputedGrade(mark, exam);
        mark.setRemarks(trimToNull(request.remarks()));
        mark.setEnteredByUser(actor);

        Mark saved = markRepository.save(mark);
        auditLogService.record(
                actor,
                "MARK_ENTERED",
                "MARK",
                String.valueOf(saved.getId()),
                Map.of(
                        "examinationId", exam.getId(),
                        "registrationNumber", student.getRegistrationNumber(),
                        "marksObtained", request.marksObtained().toPlainString(),
                        "gradeLetter", saved.getGradeLetter()
                ),
                ipAddress
        );
        return toResponse(saved);
    }

    @Transactional
    public List<MarkResponse> enterBulkMarks(BulkMarkEntryRequest request, EduCloudUserPrincipal principal, String ipAddress) {
        Examination exam = findExamOrThrow(request.examinationId());
        accessControlService.requireCanManageCourse(principal, exam.getCourse().getId());

        User actor = findActor(principal.getId());
        Set<Long> seen = new HashSet<>();
        List<MarkResponse> results = new ArrayList<>();

        for (BulkMarkEntryRequest.StudentMarkEntry entry : request.entries()) {
            if (!seen.add(entry.studentId())) {
                throw new BadRequestException("Duplicate studentId in bulk marks request: " + entry.studentId());
            }
            validateMarksRange(entry.marksObtained(), exam.getMaxMarks());

            Mark existing = markRepository.findByExaminationIdAndStudentId(exam.getId(), entry.studentId()).orElse(null);
            if (existing != null) {
                if (!request.updateExisting()) {
                    throw new ConflictException("Marks already entered for student " + entry.studentId()
                            + ". Set updateExisting=true to overwrite.");
                }
                existing.setMarksObtained(entry.marksObtained());
                applyComputedGrade(existing, exam);
                existing.setRemarks(trimToNull(entry.remarks()));
                existing.setEnteredByUser(actor);
                results.add(toResponse(markRepository.save(existing)));
            } else {
                Mark mark = new Mark();
                mark.setExamination(exam);
                mark.setStudent(findStudentOrThrow(entry.studentId()));
                mark.setMarksObtained(entry.marksObtained());
                applyComputedGrade(mark, exam);
                mark.setRemarks(trimToNull(entry.remarks()));
                mark.setEnteredByUser(actor);
                results.add(toResponse(markRepository.save(mark)));
            }
        }

        auditLogService.record(
                actor,
                "MARKS_BULK_ENTERED",
                "EXAMINATION",
                String.valueOf(exam.getId()),
                Map.of("count", results.size(), "updateExisting", request.updateExisting()),
                ipAddress
        );
        return results;
    }

    @Transactional
    public MarkResponse updateMark(Long id, MarkUpdateRequest request, EduCloudUserPrincipal principal, String ipAddress) {
        Mark mark = markRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mark record not found with id: " + id));
        Examination exam = mark.getExamination();
        accessControlService.requireCanManageCourse(principal, exam.getCourse().getId());
        validateMarksRange(request.marksObtained(), exam.getMaxMarks());

        User actor = findActor(principal.getId());
        mark.setMarksObtained(request.marksObtained());
        applyComputedGrade(mark, exam);
        mark.setRemarks(trimToNull(request.remarks()));
        mark.setEnteredByUser(actor);

        Mark saved = markRepository.save(mark);
        auditLogService.record(
                actor,
                "MARK_UPDATED",
                "MARK",
                String.valueOf(saved.getId()),
                Map.of("marksObtained", request.marksObtained().toPlainString(), "gradeLetter", saved.getGradeLetter()),
                ipAddress
        );
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<MarkResponse> listByExamination(Long examinationId, EduCloudUserPrincipal principal) {
        Examination exam = findExamOrThrow(examinationId);
        accessControlService.requireCanManageCourse(principal, exam.getCourse().getId());
        return markRepository.findByExaminationIdWithStudent(examinationId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MarkResponse> listByStudent(Long studentId) {
        findStudentOrThrow(studentId);
        return markRepository.findByStudentIdWithDetails(studentId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MarkResponse> listByUserId(Long userId) {
        Student student = studentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for current user."));
        return listByStudent(student.getId());
    }

    @Transactional(readOnly = true)
    public StudentTranscriptResponse getTranscript(Long studentId) {
        Student student = findStudentOrThrow(studentId);
        List<Mark> marks = markRepository.findByStudentIdWithDetails(studentId);

        // Group marks by course so multi-exam courses roll up into a single weighted percentage.
        Map<Long, List<Mark>> byCourse = new LinkedHashMap<>();
        for (Mark m : marks) {
            byCourse.computeIfAbsent(m.getExamination().getCourse().getId(), k -> new ArrayList<>()).add(m);
        }

        Map<Integer, List<StudentTranscriptResponse.CourseResult>> bySemester = new TreeMap<>();
        List<GradeCalculationService.CreditGradePair> allPairs = new ArrayList<>();
        BigDecimal totalCredits = BigDecimal.ZERO;

        for (List<Mark> courseMarks : byCourse.values()) {
            Course course = courseMarks.getFirst().getExamination().getCourse();
            BigDecimal weightedPct = computeCoursePercentage(courseMarks);
            boolean allPassed = courseMarks.stream()
                    .allMatch(m -> m.getMarksObtained().compareTo(m.getExamination().getPassingMarks()) >= 0);

            GradeCalculationService.GradeResult grade = gradeCalculationService.fromPercentage(weightedPct, allPassed);
            StudentTranscriptResponse.CourseResult courseResult = new StudentTranscriptResponse.CourseResult(
                    course.getId(),
                    course.getCourseCode(),
                    course.getCourseName(),
                    course.getCredits(),
                    grade.percentage(),
                    grade.gradeLetter(),
                    grade.gradePoint(),
                    grade.passed()
            );

            bySemester.computeIfAbsent(course.getSemester(), k -> new ArrayList<>()).add(courseResult);
            allPairs.add(new GradeCalculationService.CreditGradePair(course.getCredits(), grade.gradePoint()));
            totalCredits = totalCredits.add(course.getCredits());
        }

        List<StudentTranscriptResponse.SemesterResult> semesterResults = new ArrayList<>();
        for (Map.Entry<Integer, List<StudentTranscriptResponse.CourseResult>> entry : bySemester.entrySet()) {
            List<GradeCalculationService.CreditGradePair> semPairs = entry.getValue().stream()
                    .map(c -> new GradeCalculationService.CreditGradePair(c.credits(), c.gradePoint()))
                    .toList();
            BigDecimal semCredits = entry.getValue().stream()
                    .map(StudentTranscriptResponse.CourseResult::credits)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            semesterResults.add(new StudentTranscriptResponse.SemesterResult(
                    entry.getKey(),
                    gradeCalculationService.computeWeightedGpa(semPairs),
                    semCredits,
                    entry.getValue()
            ));
        }

        BigDecimal cgpa = gradeCalculationService.computeWeightedGpa(allPairs);
        return new StudentTranscriptResponse(
                student.getId(),
                student.getRegistrationNumber(),
                student.getUser().getFullName(),
                student.getDepartment().getCode(),
                student.getDepartment().getName(),
                student.getSemester(),
                cgpa,
                totalCredits,
                semesterResults
        );
    }

    @Transactional(readOnly = true)
    public StudentTranscriptResponse getTranscriptByUserId(Long userId) {
        Student student = studentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for current user."));
        return getTranscript(student.getId());
    }

    private BigDecimal computeCoursePercentage(List<Mark> courseMarks) {
        BigDecimal totalWeight = courseMarks.stream()
                .map(m -> m.getExamination().getWeightagePercent())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalWeight.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal weightedSum = BigDecimal.ZERO;
        for (Mark m : courseMarks) {
            Examination e = m.getExamination();
            BigDecimal examPct = m.getMarksObtained()
                    .multiply(HUNDRED)
                    .divide(e.getMaxMarks(), 4, RoundingMode.HALF_UP);
            weightedSum = weightedSum.add(examPct.multiply(e.getWeightagePercent()));
        }
        return weightedSum.divide(totalWeight, 2, RoundingMode.HALF_UP);
    }

    private void applyComputedGrade(Mark mark, Examination exam) {
        GradeCalculationService.GradeResult result = gradeCalculationService.computeGrade(
                mark.getMarksObtained(), exam.getMaxMarks(), exam.getPassingMarks()
        );
        mark.setGradeLetter(result.gradeLetter());
        mark.setGradePoint(result.gradePoint());
    }

    private void validateMarksRange(BigDecimal marksObtained, BigDecimal maxMarks) {
        if (marksObtained.compareTo(maxMarks) > 0) {
            throw new BadRequestException("Marks obtained (" + marksObtained + ") cannot exceed max marks (" + maxMarks + ").");
        }
    }

    private MarkResponse toResponse(Mark m) {
        Examination e = m.getExamination();
        Course c = e.getCourse();
        Student s = m.getStudent();
        GradeCalculationService.GradeResult grade = gradeCalculationService.computeGrade(
                m.getMarksObtained(), e.getMaxMarks(), e.getPassingMarks()
        );
        return new MarkResponse(
                m.getId(),
                e.getId(),
                e.getTitle(),
                e.getExamType(),
                e.getExamDate(),
                c.getId(),
                c.getCourseCode(),
                c.getCourseName(),
                c.getSemester(),
                c.getCredits(),
                s.getId(),
                s.getRegistrationNumber(),
                s.getUser().getFullName(),
                m.getMarksObtained(),
                e.getMaxMarks(),
                e.getPassingMarks(),
                grade.percentage(),
                m.getGradeLetter(),
                m.getGradePoint(),
                grade.passed(),
                m.getRemarks(),
                m.getUpdatedAt()
        );
    }

    private Examination findExamOrThrow(Long id) {
        return examinationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Examination not found with id: " + id));
    }

    private Student findStudentOrThrow(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + id));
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
