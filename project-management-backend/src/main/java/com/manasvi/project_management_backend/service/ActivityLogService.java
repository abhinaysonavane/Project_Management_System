package com.manasvi.project_management_backend.service;

import com.manasvi.project_management_backend.dto.ActivityLogResponse;
import com.manasvi.project_management_backend.entity.ActivityLog;
import com.manasvi.project_management_backend.entity.Milestone;
import com.manasvi.project_management_backend.entity.Project;
import com.manasvi.project_management_backend.entity.Task;
import com.manasvi.project_management_backend.entity.User;
import com.manasvi.project_management_backend.exception.ForbiddenException;
import com.manasvi.project_management_backend.exception.ResourceNotFoundException;
import com.manasvi.project_management_backend.repository.ActivityLogRepository;
import com.manasvi.project_management_backend.repository.MilestoneRepository;
import com.manasvi.project_management_backend.repository.ProjectMemberRepository;
import com.manasvi.project_management_backend.repository.ProjectRepository;
import com.manasvi.project_management_backend.repository.TaskAssigneeRepository;
import com.manasvi.project_management_backend.repository.TaskRepository;
import com.manasvi.project_management_backend.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ActivityLogService {
    private final ActivityLogRepository activityLogRepository;
    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final TaskRepository taskRepository;
    private final TaskAssigneeRepository taskAssigneeRepository;
    private final MilestoneRepository milestoneRepository;

    public ActivityLogService(
            ActivityLogRepository activityLogRepository,
            UserRepository userRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            TaskRepository taskRepository,
            TaskAssigneeRepository taskAssigneeRepository,
            MilestoneRepository milestoneRepository
    ) {
        this.activityLogRepository = activityLogRepository;
        this.userRepository = userRepository;
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.taskRepository = taskRepository;
        this.taskAssigneeRepository = taskAssigneeRepository;
        this.milestoneRepository = milestoneRepository;
    }

    public void log(User actor, String entityType, Long entityId, String action, String details) {
        ActivityLog activityLog = new ActivityLog();
        activityLog.setUser(actor);
        activityLog.setEntityType(entityType);
        activityLog.setEntityId(entityId);
        activityLog.setAction(action);
        activityLog.setDetails(details);
        activityLogRepository.save(activityLog);
    }

    @Transactional(readOnly = true)
    public List<ActivityLogResponse> findAll(Long projectId, Long taskId, Long userId, String actorEmail) {
        User actor = userRepository.findByEmail(actorEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        String role = actor.getRole().getName();
        if (!Set.of("SUPER_ADMIN", "ADMIN", "PROJECT_MANAGER", "EMPLOYEE").contains(role)) {
            throw new ForbiddenException("You cannot view activity logs");
        }

        List<ActivityLog> logs = activityLogRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"));
        Set<Long> taskEntityIds = logs.stream()
                .filter(log -> "TASK".equals(log.getEntityType()))
                .map(ActivityLog::getEntityId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> milestoneEntityIds = logs.stream()
                .filter(log -> "MILESTONE".equals(log.getEntityType()))
                .map(ActivityLog::getEntityId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, Long> taskProjects = taskRepository.findAllById(taskEntityIds).stream()
                .collect(Collectors.toMap(Task::getId, task -> task.getProject().getId()));
        Map<Long, Long> milestoneProjects = milestoneRepository.findAllById(milestoneEntityIds).stream()
                .collect(Collectors.toMap(Milestone::getId, milestone -> milestone.getProject().getId()));

        Set<Long> managedProjectIds = new HashSet<>(switch (role) {
            case "PROJECT_MANAGER" -> projectRepository.findByProjectManager_Id(actor.getId()).stream()
                    .map(Project::getId)
                    .collect(Collectors.toSet());
            case "EMPLOYEE" -> projectMemberRepository.findByUser_Id(actor.getId()).stream()
                    .map(member -> member.getProject().getId())
                    .collect(Collectors.toSet());
            default -> Set.of();
        });
        Set<Long> assignedTaskIds = role.equals("EMPLOYEE")
                ? taskAssigneeRepository.findByUser_Id(actor.getId()).stream()
                        .map(assignment -> assignment.getTask().getId())
                        .collect(Collectors.toSet())
                : Set.of();
        if (role.equals("EMPLOYEE")) {
            taskRepository.findAllById(assignedTaskIds).stream()
                    .map(task -> task.getProject().getId())
                    .forEach(managedProjectIds::add);
        }

        return logs.stream()
                .filter(log -> matchesFilters(log, projectId, taskId, userId, taskProjects, milestoneProjects))
                .filter(log -> canView(log, actor, role, managedProjectIds, assignedTaskIds,
                        taskProjects, milestoneProjects))
                .map(log -> toResponse(log, projectFor(log, taskProjects, milestoneProjects)))
                .toList();
    }

    private boolean matchesFilters(
            ActivityLog log,
            Long projectId,
            Long taskId,
            Long userId,
            Map<Long, Long> taskProjects,
            Map<Long, Long> milestoneProjects
    ) {
        if (projectId != null && !projectId.equals(projectFor(log, taskProjects, milestoneProjects))) {
            return false;
        }
        if (taskId != null && (!"TASK".equals(log.getEntityType()) || !taskId.equals(log.getEntityId()))) {
            return false;
        }
        return userId == null || (log.getUser() != null && userId.equals(log.getUser().getId()));
    }

    private boolean canView(
            ActivityLog log,
            User actor,
            String role,
            Set<Long> projectIds,
            Set<Long> assignedTaskIds,
            Map<Long, Long> taskProjects,
            Map<Long, Long> milestoneProjects
    ) {
        if (role.equals("SUPER_ADMIN") || role.equals("ADMIN")) {
            return true;
        }
        Long projectId = projectFor(log, taskProjects, milestoneProjects);
        if (role.equals("PROJECT_MANAGER")) {
            return projectId != null && projectIds.contains(projectId);
        }
        return (log.getUser() != null && actor.getId().equals(log.getUser().getId()))
                || (projectId != null && projectIds.contains(projectId))
                || ("TASK".equals(log.getEntityType()) && assignedTaskIds.contains(log.getEntityId()));
    }

    private Long projectFor(ActivityLog log, Map<Long, Long> taskProjects, Map<Long, Long> milestoneProjects) {
        return switch (log.getEntityType()) {
            case "PROJECT" -> log.getEntityId();
            case "TASK" -> taskProjects.get(log.getEntityId());
            case "MILESTONE" -> milestoneProjects.get(log.getEntityId());
            default -> null;
        };
    }

    private ActivityLogResponse toResponse(ActivityLog log, Long projectId) {
        User user = log.getUser();
        return new ActivityLogResponse(
                log.getId(),
                user == null ? null : user.getId(),
                user == null ? "Former user" : user.getFirstName() + " " + user.getLastName(),
                log.getEntityType(),
                log.getEntityId(),
                projectId,
                log.getAction(),
                log.getDetails(),
                log.getCreatedAt()
        );
    }
}
