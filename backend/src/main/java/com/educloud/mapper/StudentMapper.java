package com.educloud.mapper;

import com.educloud.dto.student.StudentResponse;
import com.educloud.entity.Student;

public final class StudentMapper {

    private StudentMapper() {
    }

    public static StudentResponse toResponse(Student s) {
        return new StudentResponse(
                s.getId(),
                s.getUser().getId(),
                s.getRegistrationNumber(),
                s.getUser().getFullName(),
                s.getUser().getEmail(),
                s.getUser().getPhone(),
                s.getDepartment().getId(),
                s.getDepartment().getCode(),
                s.getDepartment().getName(),
                s.getSemester(),
                s.getAcademicYear(),
                s.getEnrollmentDate(),
                s.getDateOfBirth(),
                s.getAddress(),
                s.getGuardianName(),
                s.getGuardianPhone(),
                s.getStatus(),
                s.getUser().getAvatarDocumentId(),
                s.getCreatedAt(),
                s.getUpdatedAt()
        );
    }
}
