package com.manasvi.project_management_backend.dto;

import jakarta.validation.constraints.NotNull;

public record MilestoneCompletionRequest(
        @NotNull Boolean completed
) {
}
