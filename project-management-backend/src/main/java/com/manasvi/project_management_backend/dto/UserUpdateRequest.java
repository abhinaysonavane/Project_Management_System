package com.manasvi.project_management_backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserUpdateRequest(
        @Size(max = 100) String firstName,
        @Size(max = 100) String lastName,
        @Email @Size(max = 255) String email,
        @Pattern(regexp = "(?s)^\\s*$|^.{8,72}$") String password,
        @Size(max = 50) String employeeCode,
        @Size(max = 30) String phone,
        Long departmentId,
        String roleName,
        Boolean active
) {
}
