package com.educloud.dto.attendance;

import com.educloud.entity.enums.AttendanceStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record BulkAttendanceRequest(
        @NotNull(message = "Course ID is required")
        Long courseId,

        @NotNull(message = "Attendance date is required")
        LocalDate attendanceDate,

        @NotEmpty(message = "At least one attendance record is required")
        @Valid
        List<StudentAttendanceEntry> records,

        boolean overwriteExisting
) {
    public record StudentAttendanceEntry(
            @NotNull(message = "Student ID is required")
            Long studentId,

            @NotNull(message = "Attendance status is required")
            AttendanceStatus status,

            @Size(max = 255)
            String remarks
    ) {
    }
}
