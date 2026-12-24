package com.educloud.controller;

import com.educloud.dto.common.PageResponse;
import com.educloud.dto.student.StudentCreateRequest;
import com.educloud.dto.student.StudentResponse;
import com.educloud.dto.student.StudentSelfProfileUpdateRequest;
import com.educloud.dto.student.StudentUpdateRequest;
import com.educloud.entity.enums.StudentStatus;
import com.educloud.security.AccessControlService;
import com.educloud.security.EduCloudUserPrincipal;
import com.educloud.service.StudentService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/students")
@Tag(name = "Students", description = "Student directory, profile management, and ownership-protected reads")
public class StudentController {

    private final StudentService studentService;
    private final AccessControlService accessControlService;

    public StudentController(StudentService studentService, AccessControlService accessControlService) {
        this.studentService = studentService;
        this.accessControlService = accessControlService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Search, filter, sort, and paginate students (Admin only)")
    public ResponseEntity<PageResponse<StudentResponse>> searchStudents(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Integer semester,
            @RequestParam(required = false) StudentStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "fullName") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        return ResponseEntity.ok(studentService.searchStudents(
                departmentId, semester, status, search, page, size, sortBy, sortDir
        ));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Get the authenticated student's own profile")
    public ResponseEntity<StudentResponse> getMyProfile(@AuthenticationPrincipal EduCloudUserPrincipal principal) {
        return ResponseEntity.ok(studentService.getByUserId(principal.getId()));
    }

    @PatchMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Update allowed contact fields on the authenticated student's own profile")
    public ResponseEntity<StudentResponse> updateMyProfile(
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            @Valid @RequestBody StudentSelfProfileUpdateRequest request,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(studentService.updateSelfProfile(
                principal.getId(), request, ClientIpUtil.extractIp(httpRequest)
        ));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get student by ID (Admin: any, Faculty: enrolled in assigned courses, Student: self only)")
    public ResponseEntity<StudentResponse> getStudent(
            @PathVariable Long id,
            @AuthenticationPrincipal EduCloudUserPrincipal principal) {
        accessControlService.requireCanViewStudent(principal, id);
        return ResponseEntity.ok(studentService.getStudent(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a new student account and profile (Admin only)")
    public ResponseEntity<StudentResponse> createStudent(
            @Valid @RequestBody StudentCreateRequest request,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        StudentResponse created = studentService.createStudent(
                request, principal.getId(), ClientIpUtil.extractIp(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update a student record (Admin only)")
    public ResponseEntity<StudentResponse> updateStudent(
            @PathVariable Long id,
            @Valid @RequestBody StudentUpdateRequest request,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(studentService.updateStudent(
                id, request, principal.getId(), ClientIpUtil.extractIp(httpRequest)
        ));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Soft-deactivate a student and revoke active sessions (Admin only)")
    public ResponseEntity<Void> deactivateStudent(
            @PathVariable Long id,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        studentService.deactivateStudent(id, principal.getId(), ClientIpUtil.extractIp(httpRequest));
        return ResponseEntity.noContent().build();
    }
}
