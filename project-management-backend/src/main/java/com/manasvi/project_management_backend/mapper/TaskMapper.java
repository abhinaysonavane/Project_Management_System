package com.manasvi.project_management_backend.mapper;

import com.manasvi.project_management_backend.dto.TaskRequest;
import com.manasvi.project_management_backend.dto.TaskResponse;
import com.manasvi.project_management_backend.entity.Task;
import com.manasvi.project_management_backend.entity.TaskAssignee;
import com.manasvi.project_management_backend.entity.TaskStatus;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
public class TaskMapper {
    public void updateEntity(Task task, TaskRequest request) {
        task.setTitle(request.title().trim());
        task.setDescription(request.description());
        task.setPriority(request.priority());
        task.setDueDate(request.dueDate());
    }

    public TaskResponse toResponse(Task task, List<TaskAssignee> assignees) {
        boolean overdue = task.getDueDate() != null
                && task.getDueDate().isBefore(LocalDate.now())
                && task.getStatus() != TaskStatus.COMPLETED;
        return new TaskResponse(
                task.getId(),
                task.getProject().getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus(),
                task.getPriority(),
                task.getDueDate(),
                task.getCompletedAt(),
                task.getProgressPercent(),
                overdue,
                assignees.stream().map(assignee -> assignee.getUser().getId()).toList(),
                task.getCreatedAt(),
                task.getUpdatedAt()
        );
    }
}
