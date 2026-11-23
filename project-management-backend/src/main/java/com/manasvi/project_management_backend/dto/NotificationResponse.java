package com.manasvi.project_management_backend.dto;

import java.time.LocalDateTime;

public record NotificationResponse(
        Long id,
        String title,
        String message,
        String type,
        LocalDateTime readAt,
        LocalDateTime createdAt
) {
}
