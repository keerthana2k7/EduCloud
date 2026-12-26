package com.educloud.dto.mark;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record BulkMarkEntryRequest(
        @NotNull(message = "Examination ID is required")
        Long examinationId,

        @NotEmpty(message = "At least one mark entry is required")
        @Valid
        List<StudentMarkEntry> entries,

        boolean updateExisting
) {
    public record StudentMarkEntry(
            @NotNull(message = "Student ID is required")
            Long studentId,

            @NotNull(message = "Marks obtained are required")
            @DecimalMin(value = "0.00", message = "Marks must not be negative")
            BigDecimal marksObtained,

            @Size(max = 255)
            String remarks
    ) {
    }
}
