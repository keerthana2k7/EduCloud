package com.educloud.dto.mark;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record MarkUpdateRequest(
        @NotNull(message = "Marks obtained are required")
        @DecimalMin(value = "0.00", message = "Marks must not be negative")
        BigDecimal marksObtained,

        @Size(max = 255)
        String remarks
) {
}
