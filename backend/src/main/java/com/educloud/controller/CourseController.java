package com.educloud.controller;

import com.educloud.dto.common.PageResponse;
import com.educloud.dto.course.CourseRequest;
import com.educloud.dto.course.CourseResponse;
import com.educloud.security.EduCloudUserPrincipal;
import com.educloud.service.CourseService;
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

@RestController
@RequestMapping("/api/v1/courses")
@Tag(name = "Courses", description = "Academic course catalog and management APIs")
public class CourseController {

    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    @GetMapping
    @Operation(summary = "Search, filter, sort, and paginate courses")
    public ResponseEntity<PageResponse<CourseResponse>> searchCourses(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Integer semester,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "courseCode") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        return ResponseEntity.ok(courseService.searchCourses(
                departmentId, semester, active, search, page, size, sortBy, sortDir
        ));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get course details by ID including enrollment count and assigned faculty")
    public ResponseEntity<CourseResponse> getCourse(@PathVariable Long id) {
        return ResponseEntity.ok(courseService.getCourse(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a new course (Admin only)")
    public ResponseEntity<CourseResponse> createCourse(
            @Valid @RequestBody CourseRequest request,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        CourseResponse created = courseService.createCourse(
                request, principal.getId(), ClientIpUtil.extractIp(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update an existing course (Admin only)")
    public ResponseEntity<CourseResponse> updateCourse(
            @PathVariable Long id,
            @Valid @RequestBody CourseRequest request,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(courseService.updateCourse(
                id, request, principal.getId(), ClientIpUtil.extractIp(httpRequest)
        ));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Soft-deactivate a course (Admin only)")
    public ResponseEntity<Void> deactivateCourse(
            @PathVariable Long id,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        courseService.deactivateCourse(id, principal.getId(), ClientIpUtil.extractIp(httpRequest));
        return ResponseEntity.noContent().build();
    }
}
