package com.educloud.controller;

import com.educloud.dto.common.PageResponse;
import com.educloud.dto.faculty.AssignCourseRequest;
import com.educloud.dto.faculty.FacultyCourseAssignmentResponse;
import com.educloud.dto.faculty.FacultyCreateRequest;
import com.educloud.dto.faculty.FacultyResponse;
import com.educloud.dto.faculty.FacultyUpdateRequest;
import com.educloud.entity.enums.FacultyStatus;
import com.educloud.security.AccessControlService;
import com.educloud.security.EduCloudUserPrincipal;
import com.educloud.service.FacultyService;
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
@RequestMapping("/api/v1/faculty")
@Tag(name = "Faculty", description = "Faculty directory, profiles, and course assignment APIs")
public class FacultyController {

    private final FacultyService facultyService;
    private final AccessControlService accessControlService;

    public FacultyController(FacultyService facultyService, AccessControlService accessControlService) {
        this.facultyService = facultyService;
        this.accessControlService = accessControlService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Search, filter, sort, and paginate faculty members (Admin only)")
    public ResponseEntity<PageResponse<FacultyResponse>> searchFaculty(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) FacultyStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "fullName") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        return ResponseEntity.ok(facultyService.searchFaculty(
                departmentId, status, search, page, size, sortBy, sortDir
        ));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('FACULTY')")
    @Operation(summary = "Get the authenticated faculty member's own profile")
    public ResponseEntity<FacultyResponse> getMyProfile(@AuthenticationPrincipal EduCloudUserPrincipal principal) {
        return ResponseEntity.ok(facultyService.getByUserId(principal.getId()));
    }

    @GetMapping("/me/courses")
    @PreAuthorize("hasRole('FACULTY')")
    @Operation(summary = "List courses assigned to the authenticated faculty member")
    public ResponseEntity<List<FacultyCourseAssignmentResponse>> getMyCourses(
            @AuthenticationPrincipal EduCloudUserPrincipal principal) {
        return ResponseEntity.ok(facultyService.listAssignedCoursesByUserId(principal.getId()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get faculty member by ID (Admin: any, Faculty: self only)")
    public ResponseEntity<FacultyResponse> getFaculty(
            @PathVariable Long id,
            @AuthenticationPrincipal EduCloudUserPrincipal principal) {
        accessControlService.requireCanViewFaculty(principal, id);
        return ResponseEntity.ok(facultyService.getFaculty(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a new faculty account and profile (Admin only)")
    public ResponseEntity<FacultyResponse> createFaculty(
            @Valid @RequestBody FacultyCreateRequest request,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        FacultyResponse created = facultyService.createFaculty(
                request, principal.getId(), ClientIpUtil.extractIp(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update a faculty record (Admin only)")
    public ResponseEntity<FacultyResponse> updateFaculty(
            @PathVariable Long id,
            @Valid @RequestBody FacultyUpdateRequest request,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(facultyService.updateFaculty(
                id, request, principal.getId(), ClientIpUtil.extractIp(httpRequest)
        ));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Soft-deactivate a faculty member and revoke active sessions (Admin only)")
    public ResponseEntity<Void> deactivateFaculty(
            @PathVariable Long id,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        facultyService.deactivateFaculty(id, principal.getId(), ClientIpUtil.extractIp(httpRequest));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/courses")
    @Operation(summary = "List courses assigned to a faculty member (Admin: any, Faculty: self only)")
    public ResponseEntity<List<FacultyCourseAssignmentResponse>> listFacultyCourses(
            @PathVariable Long id,
            @AuthenticationPrincipal EduCloudUserPrincipal principal) {
        accessControlService.requireCanViewFaculty(principal, id);
        return ResponseEntity.ok(facultyService.listAssignedCourses(id));
    }

    @PostMapping("/{id}/courses")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Assign a course to a faculty member for an academic year (Admin only)")
    public ResponseEntity<FacultyCourseAssignmentResponse> assignCourse(
            @PathVariable Long id,
            @Valid @RequestBody AssignCourseRequest request,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        FacultyCourseAssignmentResponse assigned = facultyService.assignCourse(
                id, request, principal.getId(), ClientIpUtil.extractIp(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(assigned);
    }

    @DeleteMapping("/{id}/courses/{assignmentId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Remove a course assignment from a faculty member (Admin only)")
    public ResponseEntity<Void> unassignCourse(
            @PathVariable Long id,
            @PathVariable Long assignmentId,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        facultyService.unassignCourse(id, assignmentId, principal.getId(), ClientIpUtil.extractIp(httpRequest));
        return ResponseEntity.noContent().build();
    }
}
