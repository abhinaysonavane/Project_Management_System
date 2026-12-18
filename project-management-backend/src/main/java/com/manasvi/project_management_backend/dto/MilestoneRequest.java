package com.manasvi.project_management_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record MilestoneRequest(
        @NotBlank @Size(max = 200) String name,
        String description,
        LocalDate dueDate
) {
}
