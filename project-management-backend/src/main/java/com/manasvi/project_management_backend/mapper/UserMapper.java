package com.manasvi.project_management_backend.mapper;

import com.manasvi.project_management_backend.dto.UserResponse;
import com.manasvi.project_management_backend.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {
    public UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmployeeCode(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getPhone(),
                user.isActive(),
                user.getRole().getName(),
                user.getDepartment() == null ? null : user.getDepartment().getId(),
                user.getDepartment() == null ? null : user.getDepartment().getName(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
