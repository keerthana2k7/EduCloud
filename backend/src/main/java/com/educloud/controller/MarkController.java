package com.educloud.controller;

import com.educloud.dto.mark.BulkMarkEntryRequest;
import com.educloud.dto.mark.MarkEntryRequest;
import com.educloud.dto.mark.MarkResponse;
import com.educloud.dto.mark.MarkUpdateRequest;
import com.educloud.dto.mark.StudentTranscriptResponse;
import com.educloud.security.AccessControlService;
import com.educloud.security.EduCloudUserPrincipal;
import com.educloud.service.MarkService;
import com.educloud.util.ClientIpUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/marks")
@Tag(name = "Marks & Grades", description = "Marks entry, server-side CBCS grading, and SGPA/CGPA transcripts")
public class MarkController {

    private final MarkService markService;
    private final AccessControlService accessControlService;

    public MarkController(MarkService markService, AccessControlService accessControlService) {
        this.markService = markService;
        this.accessControlService = accessControlService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Enter marks for a student and compute grade server-side (Admin or assigned faculty)")
    public ResponseEntity<MarkResponse> enterMark(
            @Valid @RequestBody MarkEntryRequest request,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        MarkResponse saved = markService.enterMark(request, principal, ClientIpUtil.extractIp(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PostMapping("/bulk")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Enter marks in bulk for an examination (Admin or assigned faculty)")
    public ResponseEntity<List<MarkResponse>> enterBulkMarks(
            @Valid @RequestBody BulkMarkEntryRequest request,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        List<MarkResponse> saved = markService.enterBulkMarks(
                request, principal, ClientIpUtil.extractIp(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Update marks and recompute grade server-side (Admin or assigned faculty)")
    public ResponseEntity<MarkResponse> updateMark(
            @PathVariable Long id,
            @Valid @RequestBody MarkUpdateRequest request,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(markService.updateMark(
                id, request, principal, ClientIpUtil.extractIp(httpRequest)
        ));
    }

    @GetMapping("/examination/{examinationId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "List marks for an examination (Admin or assigned faculty)")
    public ResponseEntity<List<MarkResponse>> listByExamination(
            @PathVariable Long examinationId,
            @AuthenticationPrincipal EduCloudUserPrincipal principal) {
        return ResponseEntity.ok(markService.listByExamination(examinationId, principal));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "List marks for the authenticated student")
    public ResponseEntity<List<MarkResponse>> getMyMarks(
            @AuthenticationPrincipal EduCloudUserPrincipal principal) {
        return ResponseEntity.ok(markService.listByUserId(principal.getId()));
    }

    @GetMapping("/me/transcript")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Get academic transcript with SGPA and CGPA for the authenticated student")
    public ResponseEntity<StudentTranscriptResponse> getMyTranscript(
            @AuthenticationPrincipal EduCloudUserPrincipal principal) {
        return ResponseEntity.ok(markService.getTranscriptByUserId(principal.getId()));
    }

    @GetMapping("/student/{studentId}")
    @Operation(summary = "List marks for a student (ownership-protected)")
    public ResponseEntity<List<MarkResponse>> listByStudent(
            @PathVariable Long studentId,
            @AuthenticationPrincipal EduCloudUserPrincipal principal) {
        accessControlService.requireCanViewStudent(principal, studentId);
        return ResponseEntity.ok(markService.listByStudent(studentId));
    }

    @GetMapping("/student/{studentId}/transcript")
    @Operation(summary = "Get academic transcript with SGPA and CGPA for a student (ownership-protected)")
    public ResponseEntity<StudentTranscriptResponse> getTranscript(
            @PathVariable Long studentId,
            @AuthenticationPrincipal EduCloudUserPrincipal principal) {
        accessControlService.requireCanViewStudent(principal, studentId);
        return ResponseEntity.ok(markService.getTranscript(studentId));
    }
}
