package com.manasvi.project_management_backend.dto;

public record LoginResponse(
        String token,
        String tokenType,
        AuthenticatedUserResponse user
) {
}
