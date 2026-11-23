package com.manasvi.project_management_backend.dto;

import java.time.LocalDateTime;

public record UserResponse(
        Long id,
        String employeeCode,
        String firstName,
        String lastName,
        String email,
        String phone,
        boolean active,
        String role,
        Long departmentId,
        String departmentName,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
