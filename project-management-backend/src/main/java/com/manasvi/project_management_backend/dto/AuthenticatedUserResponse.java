package com.manasvi.project_management_backend.dto;

public record AuthenticatedUserResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        String role
) {
}
