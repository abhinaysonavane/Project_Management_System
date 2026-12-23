package com.manasvi.project_management_backend.dto;

import java.time.LocalDateTime;

public record ActivityLogResponse(
        Long id,
        Long userId,
        String userName,
        String entityType,
        Long entityId,
        Long projectId,
        String action,
        String details,
        LocalDateTime createdAt
) {
}
