package com.manasvi.project_management_backend.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailyWorkUpdateRequest(
        @NotNull Long taskId,
        @NotNull LocalDate workDate,
        @DecimalMin("0.00") @DecimalMax("24.00") BigDecimal hoursWorked,
        @NotBlank @Size(max = 10000) String description,
        @DecimalMin("0") @DecimalMax("100") Integer progressPercent
) {
}
