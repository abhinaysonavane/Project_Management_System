package com.manasvi.project_management_backend.mapper;

import com.manasvi.project_management_backend.dto.ProjectRequest;
import com.manasvi.project_management_backend.dto.ProjectResponse;
import com.manasvi.project_management_backend.entity.Project;
import org.springframework.stereotype.Component;

@Component
public class ProjectMapper {
    public void updateEntity(Project project, ProjectRequest request) {
        project.setName(request.name().trim());
        project.setDescription(request.description());
        project.setStatus(request.status());
        project.setPriority(request.priority());
        project.setStartDate(request.startDate());
        project.setEndDate(request.endDate());
    }

    public ProjectResponse toResponse(Project project) {
        return new ProjectResponse(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getStatus(),
                project.getPriority(),
                project.getCompletionPercentage(),
                project.getDepartment() == null ? null : project.getDepartment().getId(),
                project.getDepartment() == null ? null : project.getDepartment().getName(),
                project.getProjectManager() == null ? null : project.getProjectManager().getId(),
                project.getProjectManager() == null
                        ? null
                        : project.getProjectManager().getFirstName() + " " + project.getProjectManager().getLastName(),
                project.getStartDate(),
                project.getEndDate(),
                project.getCreatedAt(),
                project.getUpdatedAt()
        );
    }
}
