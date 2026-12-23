package com.manasvi.project_management_backend.dto;

import com.manasvi.project_management_backend.entity.TaskStatus;

import java.time.LocalDateTime;

public record TaskStatusHistoryResponse(
        Long id,
        TaskStatus fromStatus,
        TaskStatus toStatus,
        Long changedById,
        String changedByName,
        String comment,
        LocalDateTime createdAt
) {
}
