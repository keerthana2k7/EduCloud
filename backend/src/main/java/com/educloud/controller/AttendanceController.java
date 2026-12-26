package com.educloud.controller;

import com.educloud.dto.attendance.AttendanceMarkRequest;
import com.educloud.dto.attendance.AttendanceResponse;
import com.educloud.dto.attendance.AttendanceSummaryResponse;
import com.educloud.dto.attendance.AttendanceUpdateRequest;
import com.educloud.dto.attendance.BulkAttendanceRequest;
import com.educloud.dto.attendance.LowAttendanceWarningResponse;
import com.educloud.security.AccessControlService;
import com.educloud.security.EduCloudUserPrincipal;
import com.educloud.service.AttendanceService;
import com.educloud.util.ClientIpUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/attendance")
@Tag(name = "Attendance", description = "Single & bulk attendance marking, percentage calculation, and <75% warnings")
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final AccessControlService accessControlService;

    public AttendanceController(AttendanceService attendanceService, AccessControlService accessControlService) {
        this.attendanceService = attendanceService;
        this.accessControlService = accessControlService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Mark attendance for a single student (Admin or assigned faculty)")
    public ResponseEntity<AttendanceResponse> markSingle(
            @Valid @RequestBody AttendanceMarkRequest request,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        AttendanceResponse created = attendanceService.markSingle(
                request, principal, ClientIpUtil.extractIp(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/bulk")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Mark bulk attendance for a course and date with duplicate prevention")
    public ResponseEntity<List<AttendanceResponse>> markBulk(
            @Valid @RequestBody BulkAttendanceRequest request,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        List<AttendanceResponse> saved = attendanceService.markBulk(
                request, principal, ClientIpUtil.extractIp(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Update an existing attendance record (Admin or assigned faculty)")
    public ResponseEntity<AttendanceResponse> updateAttendance(
            @PathVariable Long id,
            @Valid @RequestBody AttendanceUpdateRequest request,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(attendanceService.updateAttendance(
                id, request, principal, ClientIpUtil.extractIp(httpRequest)
        ));
    }

    @GetMapping("/course/{courseId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "List attendance records for a course on a given date")
    public ResponseEntity<List<AttendanceResponse>> listByCourseAndDate(
            @PathVariable Long courseId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @AuthenticationPrincipal EduCloudUserPrincipal principal) {
        return ResponseEntity.ok(attendanceService.listByCourseAndDate(courseId, date, principal));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "List attendance history for the authenticated student")
    public ResponseEntity<List<AttendanceResponse>> getMyAttendance(
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            @RequestParam(required = false) Long courseId) {
        return ResponseEntity.ok(attendanceService.listByUserId(principal.getId(), courseId));
    }

    @GetMapping("/me/summary")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Get per-course attendance percentage summary and <75% warning flags for current student")
    public ResponseEntity<AttendanceSummaryResponse> getMySummary(
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            @RequestParam(required = false) BigDecimal threshold) {
        return ResponseEntity.ok(attendanceService.getSummaryByUserId(principal.getId(), threshold));
    }

    @GetMapping("/student/{studentId}")
    @Operation(summary = "List attendance records for a student (ownership-protected)")
    public ResponseEntity<List<AttendanceResponse>> listByStudent(
            @PathVariable Long studentId,
            @RequestParam(required = false) Long courseId,
            @AuthenticationPrincipal EduCloudUserPrincipal principal) {
        accessControlService.requireCanViewStudent(principal, studentId);
        return ResponseEntity.ok(attendanceService.listByStudent(studentId, courseId));
    }

    @GetMapping("/student/{studentId}/summary")
    @Operation(summary = "Get attendance percentage summary for a student (ownership-protected)")
    public ResponseEntity<AttendanceSummaryResponse> getSummaryByStudent(
            @PathVariable Long studentId,
            @RequestParam(required = false) BigDecimal threshold,
            @AuthenticationPrincipal EduCloudUserPrincipal principal) {
        accessControlService.requireCanViewStudent(principal, studentId);
        return ResponseEntity.ok(attendanceService.getSummaryByStudent(studentId, threshold));
    }

    @GetMapping("/warnings")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "List students with attendance below threshold (default 75%)")
    public ResponseEntity<List<LowAttendanceWarningResponse>> listWarnings(
            @RequestParam(required = false) BigDecimal threshold,
            @AuthenticationPrincipal EduCloudUserPrincipal principal) {
        return ResponseEntity.ok(attendanceService.listWarnings(threshold, principal));
    }
}
