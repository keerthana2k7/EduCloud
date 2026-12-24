package com.educloud.mapper;

import com.educloud.dto.course.CourseResponse;
import com.educloud.entity.Course;
import com.educloud.entity.FacultyCourse;

import java.util.List;

public final class CourseMapper {

    private CourseMapper() {
    }

    public static CourseResponse toResponse(Course c, long enrolledCount, List<FacultyCourse> assignments) {
        List<CourseResponse.AssignedFacultySummary> facultySummaries = assignments.stream()
                .map(fc -> new CourseResponse.AssignedFacultySummary(
                        fc.getId(),
                        fc.getFaculty().getId(),
                        fc.getFaculty().getEmployeeCode(),
                        fc.getFaculty().getUser().getFullName(),
                        fc.getAcademicYear()
                ))
                .toList();

        return new CourseResponse(
                c.getId(),
                c.getCourseCode(),
                c.getCourseName(),
                c.getDescription(),
                c.getCredits(),
                c.getDepartment().getId(),
                c.getDepartment().getCode(),
                c.getDepartment().getName(),
                c.getSemester(),
                c.isActive(),
                enrolledCount,
                facultySummaries,
                c.getCreatedAt(),
                c.getUpdatedAt()
        );
    }
}
