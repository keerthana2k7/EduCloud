package com.educloud.controller;

import com.educloud.dto.exam.ExaminationRequest;
import com.educloud.dto.exam.ExaminationResponse;
import com.educloud.security.EduCloudUserPrincipal;
import com.educloud.service.ExaminationService;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/examinations")
@Tag(name = "Examinations", description = "Examination scheduling and assessment definitions")
public class ExaminationController {

    private final ExaminationService examinationService;

    public ExaminationController(ExaminationService examinationService) {
        this.examinationService = examinationService;
    }

    @GetMapping
    @Operation(summary = "List examinations (optionally filtered by courseId)")
    public ResponseEntity<List<ExaminationResponse>> listExaminations(
            @RequestParam(required = false) Long courseId) {
        return ResponseEntity.ok(examinationService.listExaminations(courseId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get examination details by ID")
    public ResponseEntity<ExaminationResponse> getExamination(@PathVariable Long id) {
        return ResponseEntity.ok(examinationService.getExamination(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Create an examination for a course (Admin or assigned faculty)")
    public ResponseEntity<ExaminationResponse> createExamination(
            @Valid @RequestBody ExaminationRequest request,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        ExaminationResponse created = examinationService.createExamination(
                request, principal, ClientIpUtil.extractIp(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Update an examination (Admin or assigned faculty)")
    public ResponseEntity<ExaminationResponse> updateExamination(
            @PathVariable Long id,
            @Valid @RequestBody ExaminationRequest request,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(examinationService.updateExamination(
                id, request, principal, ClientIpUtil.extractIp(httpRequest)
        ));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete an examination (Admin only)")
    public ResponseEntity<Void> deleteExamination(
            @PathVariable Long id,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        examinationService.deleteExamination(id, principal.getId(), ClientIpUtil.extractIp(httpRequest));
        return ResponseEntity.noContent().build();
    }
}
