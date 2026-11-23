package com.manasvi.project_management_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TaskReviewRequest(
        @NotBlank @Size(max = 5000) String remarks
) {
}
