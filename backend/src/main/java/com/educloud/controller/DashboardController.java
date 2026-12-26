package com.educloud.controller;

import com.educloud.dto.dashboard.AdminDashboardResponse;
import com.educloud.dto.dashboard.FacultyDashboardResponse;
import com.educloud.dto.dashboard.StudentDashboardResponse;
import com.educloud.security.EduCloudUserPrincipal;
import com.educloud.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@Tag(name = "Dashboards", description = "Role-specific KPI and chart summary endpoints")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get Administrator dashboard KPIs and department distribution chart data")
    public ResponseEntity<AdminDashboardResponse> adminDashboard(
            @AuthenticationPrincipal EduCloudUserPrincipal principal) {
        return ResponseEntity.ok(dashboardService.getAdminDashboard(principal));
    }

    @GetMapping("/faculty")
    @PreAuthorize("hasRole('FACULTY')")
    @Operation(summary = "Get Faculty dashboard KPIs and assigned course overview")
    public ResponseEntity<FacultyDashboardResponse> facultyDashboard(
            @AuthenticationPrincipal EduCloudUserPrincipal principal) {
        return ResponseEntity.ok(dashboardService.getFacultyDashboard(principal));
    }

    @GetMapping("/student")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Get Student dashboard KPIs, CGPA, attendance summary, and announcement count")
    public ResponseEntity<StudentDashboardResponse> studentDashboard(
            @AuthenticationPrincipal EduCloudUserPrincipal principal) {
        return ResponseEntity.ok(dashboardService.getStudentDashboard(principal));
    }
}
