package com.manasvi.project_management_backend.service;

import com.manasvi.project_management_backend.dto.DailyWorkUpdateRequest;
import com.manasvi.project_management_backend.dto.DailyWorkUpdateResponse;
import com.manasvi.project_management_backend.entity.DailyWorkUpdate;
import com.manasvi.project_management_backend.entity.Task;
import com.manasvi.project_management_backend.entity.User;
import com.manasvi.project_management_backend.exception.BadRequestException;
import com.manasvi.project_management_backend.exception.ForbiddenException;
import com.manasvi.project_management_backend.exception.ResourceNotFoundException;
import com.manasvi.project_management_backend.repository.DailyWorkUpdateRepository;
import com.manasvi.project_management_backend.repository.TaskAssigneeRepository;
import com.manasvi.project_management_backend.repository.TaskRepository;
import com.manasvi.project_management_backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class DailyWorkUpdateService {
    private final DailyWorkUpdateRepository updateRepository;
    private final TaskRepository taskRepository;
    private final TaskAssigneeRepository taskAssigneeRepository;
    private final UserRepository userRepository;
    private final ActivityLogService activityLogService;

    public DailyWorkUpdateService(
            DailyWorkUpdateRepository updateRepository,
            TaskRepository taskRepository,
            TaskAssigneeRepository taskAssigneeRepository,
            UserRepository userRepository,
            ActivityLogService activityLogService
    ) {
        this.updateRepository = updateRepository;
        this.taskRepository = taskRepository;
        this.taskAssigneeRepository = taskAssigneeRepository;
        this.userRepository = userRepository;
        this.activityLogService = activityLogService;
    }

    @Transactional
    public DailyWorkUpdateResponse create(DailyWorkUpdateRequest request, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        if (!actor.getRole().getName().equals("EMPLOYEE")) {
            throw new ForbiddenException("Only employees can submit daily work updates");
        }
        Task task = getTask(request.taskId());
        if (!taskAssigneeRepository.existsByTask_IdAndUser_Id(task.getId(), actor.getId())) {
            throw new ForbiddenException("You can only report work for tasks assigned to you");
        }
        if (request.workDate() == null) {
            throw new BadRequestException("Work date is required");
        }
        if (request.description() == null || request.description().isBlank()) {
            throw new BadRequestException("Work summary cannot be blank");
        }
        if (request.hoursWorked() != null
                && (request.hoursWorked().signum() < 0 || request.hoursWorked().compareTo(new java.math.BigDecimal("24")) > 0)) {
            throw new BadRequestException("Hours worked must be between 0 and 24");
        }
        if (request.progressPercent() != null
                && (request.progressPercent() < 0 || request.progressPercent() > 100)) {
            throw new BadRequestException("Progress must be between 0 and 100 percent");
        }

        DailyWorkUpdate update = new DailyWorkUpdate();
        update.setTask(task);
        update.setUser(actor);
        update.setWorkDate(request.workDate());
        update.setHoursWorked(request.hoursWorked());
        update.setDescription(request.description().trim());
        update.setProgressPercent(request.progressPercent() == null
                ? null
                : request.progressPercent().byteValue());
        DailyWorkUpdate saved = updateRepository.save(update);
        activityLogService.log(actor, "TASK", task.getId(), "DAILY_WORK_UPDATE_CREATED",
                request.workDate() + ": " + task.getTitle());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<DailyWorkUpdateResponse> find(
            Long userId,
            Long taskId,
            Long projectId,
            LocalDate fromDate,
            LocalDate toDate,
            String actorEmail
    ) {
        User actor = getUserByEmail(actorEmail);
        if (fromDate != null && toDate != null && toDate.isBefore(fromDate)) {
            throw new BadRequestException("End date cannot be before start date");
        }

        String role = actor.getRole().getName();
        if (role.equals("EMPLOYEE")) {
            if (userId != null && !userId.equals(actor.getId())) {
                throw new ForbiddenException("You can only view your own work updates");
            }
            userId = actor.getId();
        } else if (!role.equals("SUPER_ADMIN") && !role.equals("ADMIN") && !role.equals("PROJECT_MANAGER")) {
            throw new ForbiddenException("You cannot view daily work updates");
        }

        return updateRepository.search(userId, taskId, projectId, fromDate, toDate).stream()
                .filter(update -> roleNotManagerOrAssignedProject(actor, role, update.getTask()))
                .map(this::toResponse)
                .toList();
    }

    private boolean roleNotManagerOrAssignedProject(User actor, String role, Task task) {
        if (!role.equals("PROJECT_MANAGER")) {
            return true;
        }
        return task.getProject().getProjectManager() != null
                && task.getProject().getProjectManager().getId().equals(actor.getId());
    }

    private DailyWorkUpdateResponse toResponse(DailyWorkUpdate update) {
        Task task = update.getTask();
        User author = update.getUser();
        return new DailyWorkUpdateResponse(
                update.getId(),
                task.getId(),
                task.getTitle(),
                task.getProject().getId(),
                task.getProject().getName(),
                author.getId(),
                author.getFirstName() + " " + author.getLastName(),
                author.getRole().getName(),
                update.getWorkDate(),
                update.getHoursWorked(),
                update.getDescription(),
                update.getProgressPercent(),
                update.getCreatedAt()
        );
    }

    private Task getTask(Long id) {
        return taskRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Task not found"));
    }

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
