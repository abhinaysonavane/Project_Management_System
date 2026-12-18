package com.manasvi.project_management_backend.dto;

import java.time.LocalDateTime;

public record CommentResponse(
        Long id,
        Long taskId,
        Long projectId,
        String content,
        Long authorId,
        String authorName,
        String authorRole,
        LocalDateTime createdAt
) {
}
