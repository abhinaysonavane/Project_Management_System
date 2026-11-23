package com.manasvi.project_management_backend.service;

import com.manasvi.project_management_backend.dto.DashboardSummaryResponse;
import com.manasvi.project_management_backend.entity.Project;
import com.manasvi.project_management_backend.entity.ProjectStatus;
import com.manasvi.project_management_backend.entity.Task;
import com.manasvi.project_management_backend.entity.TaskAssignee;
import com.manasvi.project_management_backend.entity.TaskStatus;
import com.manasvi.project_management_backend.entity.User;
import com.manasvi.project_management_backend.exception.ForbiddenException;
import com.manasvi.project_management_backend.exception.ResourceNotFoundException;
import com.manasvi.project_management_backend.repository.ProjectRepository;
import com.manasvi.project_management_backend.repository.TaskAssigneeRepository;
import com.manasvi.project_management_backend.repository.TaskRepository;
import com.manasvi.project_management_backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class ReportService {
    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final TaskAssigneeRepository taskAssigneeRepository;
    private final UserRepository userRepository;

    public ReportService(
            ProjectRepository projectRepository,
            TaskRepository taskRepository,
            TaskAssigneeRepository taskAssigneeRepository,
            UserRepository userRepository
    ) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.taskAssigneeRepository = taskAssigneeRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getSummary(String email) {
        User actor = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        List<Project> projects;
        List<Task> tasks;
        switch (actor.getRole().getName()) {
            case "SUPER_ADMIN", "ADMIN" -> {
                projects = projectRepository.findAll();
                tasks = taskRepository.findAll();
            }
            case "PROJECT_MANAGER" -> {
                projects = projectRepository.findByProjectManager_Id(actor.getId());
                List<Long> projectIds = projects.stream().map(Project::getId).toList();
                tasks = projectIds.isEmpty() ? List.of() : taskRepository.findByProject_IdIn(projectIds);
            }
            case "EMPLOYEE" -> {
                projects = projectRepository.findAllForMember(actor.getId());
                tasks = taskAssigneeRepository.findByUser_Id(actor.getId()).stream()
                        .map(TaskAssignee::getTask)
                        .toList();
            }
            default -> throw new ForbiddenException("You cannot view dashboard summaries");
        }

        LocalDate today = LocalDate.now();
        long ongoingProjects = projects.stream()
                .filter(project -> project.getStatus() == ProjectStatus.IN_PROGRESS
                        || project.getStatus() == ProjectStatus.ON_HOLD)
                .count();
        long completedProjects = projects.stream()
                .filter(project -> project.getStatus() == ProjectStatus.COMPLETED)
                .count();
        long pendingTasks = countStatus(tasks, TaskStatus.PENDING);
        long inProgressTasks = countStatus(tasks, TaskStatus.IN_PROGRESS);
        long underReviewTasks = countStatus(tasks, TaskStatus.UNDER_REVIEW);
        long overdueTasks = tasks.stream()
                .filter(task -> task.getDueDate() != null
                        && task.getDueDate().isBefore(today)
                        && task.getStatus() != TaskStatus.COMPLETED)
                .count();
        return new DashboardSummaryResponse(
                projects.size(),
                ongoingProjects,
                completedProjects,
                pendingTasks,
                inProgressTasks,
                underReviewTasks,
                overdueTasks
        );
    }

    private long countStatus(List<Task> tasks, TaskStatus status) {
        return tasks.stream().filter(task -> task.getStatus() == status).count();
    }
}
