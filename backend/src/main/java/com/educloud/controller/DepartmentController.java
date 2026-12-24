package com.educloud.controller;

import com.educloud.dto.department.DepartmentRequest;
import com.educloud.dto.department.DepartmentResponse;
import com.educloud.security.EduCloudUserPrincipal;
import com.educloud.service.DepartmentService;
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
@RequestMapping("/api/v1/departments")
@Tag(name = "Departments", description = "Academic department management APIs")
public class DepartmentController {

    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @GetMapping
    @Operation(summary = "List academic departments (optionally filter active departments only)")
    public ResponseEntity<List<DepartmentResponse>> listDepartments(
            @RequestParam(defaultValue = "false") boolean activeOnly) {
        return ResponseEntity.ok(departmentService.listDepartments(activeOnly));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a department by ID")
    public ResponseEntity<DepartmentResponse> getDepartment(@PathVariable Long id) {
        return ResponseEntity.ok(departmentService.getDepartment(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a new department (Admin only)")
    public ResponseEntity<DepartmentResponse> createDepartment(
            @Valid @RequestBody DepartmentRequest request,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        DepartmentResponse created = departmentService.createDepartment(
                request, principal.getId(), ClientIpUtil.extractIp(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update an existing department (Admin only)")
    public ResponseEntity<DepartmentResponse> updateDepartment(
            @PathVariable Long id,
            @Valid @RequestBody DepartmentRequest request,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(departmentService.updateDepartment(
                id, request, principal.getId(), ClientIpUtil.extractIp(httpRequest)
        ));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Soft-deactivate a department (Admin only)")
    public ResponseEntity<Void> deactivateDepartment(
            @PathVariable Long id,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        departmentService.deactivateDepartment(id, principal.getId(), ClientIpUtil.extractIp(httpRequest));
        return ResponseEntity.noContent().build();
    }
}
