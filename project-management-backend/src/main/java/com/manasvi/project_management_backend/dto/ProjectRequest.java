package com.manasvi.project_management_backend.dto;

import com.manasvi.project_management_backend.entity.Priority;
import com.manasvi.project_management_backend.entity.ProjectStatus;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ProjectRequest(
        @NotBlank @Size(max = 200) String name,
        String description,
        @NotNull ProjectStatus status,
        @NotNull Priority priority,
        Long departmentId,
        Long projectManagerId,
        LocalDate startDate,
        LocalDate endDate
) {
    @AssertTrue(message = "endDate cannot be before startDate")
    public boolean isDateRangeValid() {
        return startDate == null || endDate == null || !endDate.isBefore(startDate);
    }
}
