package com.manasvi.project_management_backend.dto;

import com.manasvi.project_management_backend.entity.Priority;
import com.manasvi.project_management_backend.entity.TaskStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record TaskResponse(
        Long id,
        Long projectId,
        String title,
        String description,
        TaskStatus status,
        Priority priority,
        LocalDate dueDate,
        LocalDateTime completedAt,
        Byte progressPercent,
        boolean overdue,
        List<Long> assigneeIds,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
