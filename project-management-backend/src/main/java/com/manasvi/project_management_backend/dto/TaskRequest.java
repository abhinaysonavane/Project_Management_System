package com.manasvi.project_management_backend.dto;

import com.manasvi.project_management_backend.entity.Priority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record TaskRequest(
        @NotNull Long projectId,
        @NotBlank @Size(max = 200) String title,
        String description,
        @NotNull Priority priority,
        LocalDate dueDate,
        @NotEmpty List<@NotNull Long> assigneeIds
) {
}
