package com.educloud.controller;

import com.educloud.security.EduCloudUserPrincipal;
import com.educloud.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "Reports & Analytics", description = "Institution analytics and formula-safe CSV exports")
public class ReportController {

    private static final MediaType TEXT_CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/analytics")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get institution-wide KPI analytics and low-attendance warning report (Admin only)")
    public ResponseEntity<Map<String, Object>> analytics(
            @RequestParam(required = false) BigDecimal threshold,
            @AuthenticationPrincipal EduCloudUserPrincipal principal) {
        return ResponseEntity.ok(reportService.getAnalytics(threshold, principal));
    }

    @GetMapping("/students.csv")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Export students directory as CSV (Admin only)")
    public ResponseEntity<byte[]> exportStudentsCsv() {
        return csvResponse("educloud-students.csv", reportService.exportStudentsCsv());
    }

    @GetMapping("/attendance-warnings.csv")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Export low-attendance warnings as CSV")
    public ResponseEntity<byte[]> exportAttendanceWarningsCsv(
            @RequestParam(required = false) BigDecimal threshold,
            @AuthenticationPrincipal EduCloudUserPrincipal principal) {
        return csvResponse("educloud-attendance-warnings.csv", reportService.exportAttendanceWarningsCsv(threshold, principal));
    }

    @GetMapping("/marks.csv")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Export examination marks and grades as CSV (Admin or assigned faculty)")
    public ResponseEntity<byte[]> exportMarksCsv(
            @RequestParam Long examinationId,
            @AuthenticationPrincipal EduCloudUserPrincipal principal) {
        return csvResponse("educloud-marks-exam-" + examinationId + ".csv", reportService.exportMarksCsv(examinationId, principal));
    }

    private ResponseEntity<byte[]> csvResponse(String filename, String content) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .header("X-Content-Type-Options", "nosniff")
                .contentType(TEXT_CSV)
                .body(content.getBytes(StandardCharsets.UTF_8));
    }
}
