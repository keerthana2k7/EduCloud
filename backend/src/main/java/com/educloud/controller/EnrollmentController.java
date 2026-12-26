package com.educloud.controller;

import com.educloud.dto.enrollment.EnrollmentCreateRequest;
import com.educloud.dto.enrollment.EnrollmentResponse;
import com.educloud.dto.enrollment.EnrollmentStatusUpdateRequest;
import com.educloud.security.AccessControlService;
import com.educloud.security.EduCloudUserPrincipal;
import com.educloud.service.EnrollmentService;
import com.educloud.util.ClientIpUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/enrollments")
@Tag(name = "Enrollments", description = "Duplicate-safe student course enrollment management")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;
    private final AccessControlService accessControlService;

    public EnrollmentController(EnrollmentService enrollmentService, AccessControlService accessControlService) {
        this.enrollmentService = enrollmentService;
        this.accessControlService = accessControlService;
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "List enrollments for the authenticated student")
    public ResponseEntity<List<EnrollmentResponse>> getMyEnrollments(
            @AuthenticationPrincipal EduCloudUserPrincipal principal) {
        return ResponseEntity.ok(enrollmentService.listByUserId(principal.getId()));
    }

    @GetMapping("/student/{studentId}")
    @Operation(summary = "List enrollments for a student (Admin: any, Faculty: taught students, Student: self)")
    public ResponseEntity<List<EnrollmentResponse>> listByStudent(
            @PathVariable Long studentId,
            @AuthenticationPrincipal EduCloudUserPrincipal principal) {
        accessControlService.requireCanViewStudent(principal, studentId);
        return ResponseEntity.ok(enrollmentService.listByStudent(studentId));
    }

    @GetMapping("/course/{courseId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "List actively enrolled students in a course (Admin or assigned faculty)")
    public ResponseEntity<List<EnrollmentResponse>> listByCourse(
            @PathVariable Long courseId,
            @AuthenticationPrincipal EduCloudUserPrincipal principal) {
        accessControlService.requireCanManageCourse(principal, courseId);
        return ResponseEntity.ok(enrollmentService.listActiveByCourse(courseId));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Enroll a student into a course for an academic year (Admin only)")
    public ResponseEntity<EnrollmentResponse> enroll(
            @Valid @RequestBody EnrollmentCreateRequest request,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        EnrollmentResponse created = enrollmentService.enroll(
                request, principal.getId(), ClientIpUtil.extractIp(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update enrollment status (ENROLLED, DROPPED, COMPLETED) (Admin only)")
    public ResponseEntity<EnrollmentResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody EnrollmentStatusUpdateRequest request,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(enrollmentService.updateStatus(
                id, request.status(), principal.getId(), ClientIpUtil.extractIp(httpRequest)
        ));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Drop an enrollment (soft status change to DROPPED) (Admin only)")
    public ResponseEntity<Void> dropEnrollment(
            @PathVariable Long id,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        enrollmentService.dropEnrollment(id, principal.getId(), ClientIpUtil.extractIp(httpRequest));
        return ResponseEntity.noContent().build();
    }
}
