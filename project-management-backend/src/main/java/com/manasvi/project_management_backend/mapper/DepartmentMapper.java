package com.manasvi.project_management_backend.mapper;

import com.manasvi.project_management_backend.dto.DepartmentRequest;
import com.manasvi.project_management_backend.dto.DepartmentResponse;
import com.manasvi.project_management_backend.entity.Department;
import org.springframework.stereotype.Component;

@Component
public class DepartmentMapper {
    public Department toEntity(DepartmentRequest request) {
        Department department = new Department();
        department.setName(request.name().trim());
        department.setDescription(request.description());
        return department;
    }

    public void updateEntity(Department department, DepartmentRequest request) {
        department.setName(request.name().trim());
        department.setDescription(request.description());
    }

    public DepartmentResponse toResponse(Department department) {
        return new DepartmentResponse(
                department.getId(),
                department.getName(),
                department.getDescription(),
                department.getCreatedAt(),
                department.getUpdatedAt()
        );
    }
}
