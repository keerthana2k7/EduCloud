package com.educloud.mapper;

import com.educloud.dto.faculty.FacultyCourseAssignmentResponse;
import com.educloud.dto.faculty.FacultyResponse;
import com.educloud.entity.Faculty;
import com.educloud.entity.FacultyCourse;

public final class FacultyMapper {

    private FacultyMapper() {
    }

    public static FacultyResponse toResponse(Faculty f) {
        return new FacultyResponse(
                f.getId(),
                f.getUser().getId(),
                f.getEmployeeCode(),
                f.getUser().getFullName(),
                f.getUser().getEmail(),
                f.getUser().getPhone(),
                f.getDepartment().getId(),
                f.getDepartment().getCode(),
                f.getDepartment().getName(),
                f.getDesignation(),
                f.getQualification(),
                f.getJoiningDate(),
                f.getStatus(),
                f.getCreatedAt(),
                f.getUpdatedAt()
        );
    }

    public static FacultyCourseAssignmentResponse toAssignmentResponse(FacultyCourse fc) {
        return new FacultyCourseAssignmentResponse(
                fc.getId(),
                fc.getFaculty().getId(),
                fc.getFaculty().getUser().getFullName(),
                fc.getFaculty().getEmployeeCode(),
                fc.getCourse().getId(),
                fc.getCourse().getCourseCode(),
                fc.getCourse().getCourseName(),
                fc.getCourse().getCredits(),
                fc.getCourse().getSemester(),
                fc.getCourse().getDepartment().getCode(),
                fc.getAcademicYear(),
                fc.getAssignedAt()
        );
    }
}
