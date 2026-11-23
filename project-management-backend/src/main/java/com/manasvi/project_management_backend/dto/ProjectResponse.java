package com.manasvi.project_management_backend.dto;

import com.manasvi.project_management_backend.entity.Priority;
import com.manasvi.project_management_backend.entity.ProjectStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ProjectResponse(
        Long id,
        String name,
        String description,
        ProjectStatus status,
        Priority priority,
        Byte completionPercentage,
        Long departmentId,
        String departmentName,
        Long projectManagerId,
        String projectManagerName,
        LocalDate startDate,
        LocalDate endDate,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
