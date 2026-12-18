package com.manasvi.project_management_backend.dto;

import java.time.LocalDateTime;

public record ProjectDocumentResponse(
        Long id,
        Long projectId,
        String fileName,
        String fileType,
        Long fileSize,
        String uploadedBy,
        LocalDateTime createdAt
) {
}
