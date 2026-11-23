package com.manasvi.project_management_backend.dto;

import com.manasvi.project_management_backend.entity.TaskStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record TaskStatusUpdateRequest(
        @NotNull TaskStatus status,
        @Min(0) @Max(100) Integer progressPercent
) {
}
