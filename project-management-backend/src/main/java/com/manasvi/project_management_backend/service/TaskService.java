package com.manasvi.project_management_backend.service;

import com.manasvi.project_management_backend.dto.TaskRequest;
import com.manasvi.project_management_backend.dto.TaskResponse;
import com.manasvi.project_management_backend.dto.TaskReviewRequest;
import com.manasvi.project_management_backend.dto.TaskStatusHistoryResponse;
import com.manasvi.project_management_backend.dto.TaskStatusUpdateRequest;
import com.manasvi.project_management_backend.entity.Project;
import com.manasvi.project_management_backend.entity.Task;
import com.manasvi.project_management_backend.entity.TaskAssignee;
import com.manasvi.project_management_backend.entity.TaskAssigneeId;
import com.manasvi.project_management_backend.entity.TaskStatus;
import com.manasvi.project_management_backend.entity.TaskStatusHistory;
import com.manasvi.project_management_backend.entity.User;
import com.manasvi.project_management_backend.exception.BadRequestException;
import com.manasvi.project_management_backend.exception.ForbiddenException;
import com.manasvi.project_management_backend.exception.ResourceNotFoundException;
import com.manasvi.project_management_backend.mapper.TaskMapper;
import com.manasvi.project_management_backend.repository.ProjectMemberRepository;
import com.manasvi.project_management_backend.repository.ProjectRepository;
import com.manasvi.project_management_backend.repository.TaskAssigneeRepository;
import com.manasvi.project_management_backend.repository.TaskRepository;
import com.manasvi.project_management_backend.repository.TaskStatusHistoryRepository;
import com.manasvi.project_management_backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class TaskService {
    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final TaskAssigneeRepository taskAssigneeRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final TaskStatusHistoryRepository taskStatusHistoryRepository;
    private final TaskMapper taskMapper;
    private final NotificationService notificationService;
    private final ActivityLogService activityLogService;

    public TaskService(
            TaskRepository taskRepository,
            ProjectRepository projectRepository,
            UserRepository userRepository,
            TaskAssigneeRepository taskAssigneeRepository,
            ProjectMemberRepository projectMemberRepository,
            TaskStatusHistoryRepository taskStatusHistoryRepository,
            TaskMapper taskMapper,
            NotificationService notificationService,
            ActivityLogService activityLogService
    ) {
        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.taskAssigneeRepository = taskAssigneeRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.taskStatusHistoryRepository = taskStatusHistoryRepository;
        this.taskMapper = taskMapper;
        this.notificationService = notificationService;
        this.activityLogService = activityLogService;
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> findAll(String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        List<Task> tasks = switch (actor.getRole().getName()) {
            case "SUPER_ADMIN", "ADMIN" -> taskRepository.findAll();
            case "PROJECT_MANAGER" -> {
                List<Long> projectIds = projectRepository.findByProjectManager_Id(actor.getId())
                        .stream()
                        .map(Project::getId)
                        .toList();
                yield projectIds.isEmpty() ? List.of() : taskRepository.findByProject_IdIn(projectIds);
            }
            case "EMPLOYEE" -> taskAssigneeRepository.findByUser_Id(actor.getId())
                    .stream()
                    .map(TaskAssignee::getTask)
                    .toList();
            default -> throw new ForbiddenException("You cannot view tasks");
        };
        return tasks.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public TaskResponse findById(Long id, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        Task task = getTask(id);
        ensureCanView(actor, task);
        return toResponse(task);
    }

    @Transactional(readOnly = true)
    public List<TaskStatusHistoryResponse> findStatusHistory(Long taskId, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        Task task = getTask(taskId);
        ensureCanView(actor, task);
        return taskStatusHistoryRepository.findByTask_IdOrderByCreatedAtAsc(taskId).stream()
                .map(history -> {
                    User changedBy = history.getChangedBy();
                    return new TaskStatusHistoryResponse(
                            history.getId(),
                            history.getFromStatus(),
                            history.getToStatus(),
                            changedBy == null ? null : changedBy.getId(),
                            changedBy == null ? "Former user" : changedBy.getFirstName() + " " + changedBy.getLastName(),
                            history.getComment(),
                            history.getCreatedAt()
                    );
                })
                .toList();
    }

    @Transactional
    public TaskResponse create(TaskRequest request, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        Project project = getProject(request.projectId());
        ensureCanManageProject(actor, project);
        validateAssigneeIds(request.assigneeIds());

        Task task = new Task();
        task.setProject(project);
        task.setCreatedBy(actor);
        task.setStatus(TaskStatus.PENDING);
        task.setProgressPercent((byte) 0);
        taskMapper.updateEntity(task, request);
        Task saved = taskRepository.save(task);

        recordStatusChange(saved, null, TaskStatus.PENDING, null, actor);
        assignUsers(saved, request.assigneeIds(), project, new HashSet<>(request.assigneeIds()), actor);
        recalculateProjectCompletion(project.getId());
        activityLogService.log(actor, "TASK", saved.getId(), "TASK_CREATED", saved.getTitle());
        return toResponse(saved);
    }

    @Transactional
    public TaskResponse update(Long id, TaskRequest request, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        Task task = getTask(id);
        ensureCanManageProject(actor, task.getProject());
        if (!task.getProject().getId().equals(request.projectId())) {
            throw new BadRequestException("A task cannot be moved to another project");
        }
        validateAssigneeIds(request.assigneeIds());

        Set<Long> previousAssigneeIds = new HashSet<>(
                taskAssigneeRepository.findByTask_Id(task.getId()).stream()
                        .map(assignee -> assignee.getUser().getId())
                        .toList()
        );
        taskMapper.updateEntity(task, request);
        Task saved = taskRepository.save(task);
        replaceAssignees(saved, request.assigneeIds(), task.getProject(), previousAssigneeIds, actor);
        return toResponse(saved);
    }

    @Transactional
    public void delete(Long id, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        Task task = getTask(id);
        ensureCanManageProject(actor, task.getProject());
        Long projectId = task.getProject().getId();
        taskRepository.delete(task);
        recalculateProjectCompletion(projectId);
        activityLogService.log(actor, "TASK", id, "TASK_DELETED", task.getTitle());
    }

    @Transactional
    public TaskResponse updateStatus(Long id, TaskStatusUpdateRequest request, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        if (!actor.getRole().getName().equals("EMPLOYEE")) {
            throw new ForbiddenException("Only employees can update their task progress");
        }

        Task task = getTask(id);
        if (!taskAssigneeRepository.existsByTask_IdAndUser_Id(task.getId(), actor.getId())) {
            throw new ForbiddenException("You can only update tasks assigned to you");
        }

        TaskStatus previousStatus = task.getStatus();
        TaskStatus targetStatus = request.status();
        if (targetStatus != previousStatus && !isEmployeeTransitionAllowed(previousStatus, targetStatus)) {
            throw new BadRequestException("Invalid employee task status transition");
        }
        if (previousStatus == TaskStatus.UNDER_REVIEW && request.progressPercent() != null) {
            throw new BadRequestException("Task progress cannot be changed while it is under review");
        }
        if (targetStatus == previousStatus && request.progressPercent() != null
                && previousStatus != TaskStatus.IN_PROGRESS) {
            throw new BadRequestException("Progress can only be updated while a task is in progress");
        }

        if (request.progressPercent() != null) {
            task.setProgressPercent(request.progressPercent().byteValue());
        } else if (targetStatus == TaskStatus.IN_PROGRESS && task.getProgressPercent() == 0) {
            task.setProgressPercent((byte) 1);
        } else if (targetStatus == TaskStatus.UNDER_REVIEW) {
            task.setProgressPercent((byte) 100);
        }

        if (targetStatus != previousStatus) {
            task.setStatus(targetStatus);
            task.setCompletedAt(null);
            recordStatusChange(task, previousStatus, targetStatus, null, actor);
        }
        Task saved = taskRepository.save(task);
        if (targetStatus != previousStatus && targetStatus == TaskStatus.UNDER_REVIEW
                && task.getProject().getProjectManager() != null) {
            notificationService.create(
                    task.getProject().getProjectManager(),
                    "Task submitted for review",
                    actor.getFirstName() + " submitted " + task.getTitle() + " for review",
                    "TASK_SUBMITTED"
            );
        }
        if (targetStatus != previousStatus) {
            activityLogService.log(actor, "TASK", task.getId(), "TASK_STATUS_CHANGED",
                    previousStatus + " -> " + targetStatus);
            recalculateProjectCompletion(task.getProject().getId());
        }
        return toResponse(saved);
    }

    @Transactional
    public TaskResponse approve(Long id, String actorEmail) {
        return review(id, actorEmail, TaskStatus.COMPLETED, null);
    }

    @Transactional
    public TaskResponse requestChanges(Long id, TaskReviewRequest request, String actorEmail) {
        return review(id, actorEmail, TaskStatus.IN_PROGRESS, request.remarks().trim());
    }

    private TaskResponse review(Long id, String actorEmail, TaskStatus targetStatus, String remarks) {
        User actor = getUserByEmail(actorEmail);
        if (!actor.getRole().getName().equals("PROJECT_MANAGER")) {
            throw new ForbiddenException("Only the assigned project manager can review tasks");
        }
        Task task = getTask(id);
        ensureCanManageProject(actor, task.getProject());
        if (task.getStatus() != TaskStatus.UNDER_REVIEW) {
            throw new BadRequestException("Only tasks under review can be reviewed");
        }

        TaskStatus previousStatus = task.getStatus();
        task.setStatus(targetStatus);
        if (targetStatus == TaskStatus.COMPLETED) {
            task.setCompletedAt(LocalDateTime.now());
            task.setProgressPercent((byte) 100);
        } else {
            task.setCompletedAt(null);
        }
        Task saved = taskRepository.save(task);
        recordStatusChange(saved, previousStatus, targetStatus, remarks, actor);
        recalculateProjectCompletion(task.getProject().getId());

        String title = targetStatus == TaskStatus.COMPLETED ? "Task approved" : "Changes requested";
        String message = targetStatus == TaskStatus.COMPLETED
                ? "Your task \"" + task.getTitle() + "\" was approved"
                : "Changes were requested for \"" + task.getTitle() + "\": " + remarks;
        for (TaskAssignee assignee : taskAssigneeRepository.findByTask_Id(task.getId())) {
            notificationService.create(assignee.getUser(), title, message, "TASK_REVIEW_RESULT");
        }
        activityLogService.log(actor, "TASK", task.getId(),
                targetStatus == TaskStatus.COMPLETED ? "TASK_APPROVED" : "TASK_CHANGES_REQUESTED",
                remarks);
        return toResponse(saved);
    }

    private void replaceAssignees(
            Task task,
            List<Long> requestedIds,
            Project project,
            Set<Long> previousIds,
            User actor
    ) {
        Set<Long> requested = new HashSet<>(requestedIds);
        for (TaskAssignee assignment : taskAssigneeRepository.findByTask_Id(task.getId())) {
            if (!requested.contains(assignment.getUser().getId())) {
                taskAssigneeRepository.delete(assignment);
            }
        }
        Set<Long> newlyAdded = new HashSet<>(requested);
        newlyAdded.removeAll(previousIds);
        assignUsers(task, requestedIds, project, newlyAdded, actor);
    }

    private void assignUsers(Task task, List<Long> userIds, Project project, Set<Long> notifyIds, User actor) {
        List<TaskAssignee> assignments = new ArrayList<>();
        for (Long userId : userIds) {
            User user = getUserById(userId);
            if (!user.isActive() || !user.getRole().getName().equals("EMPLOYEE")) {
                throw new BadRequestException("Tasks can only be assigned to active employees");
            }
            if (!projectMemberRepository.existsByProject_IdAndUser_Id(project.getId(), userId)) {
                throw new BadRequestException("Task assignees must be members of the project team");
            }
            TaskAssignee assignment = new TaskAssignee();
            assignment.setId(new TaskAssigneeId(task.getId(), userId));
            assignment.setTask(task);
            assignment.setUser(user);
            assignments.add(assignment);
            if (notifyIds.contains(userId)) {
                notificationService.create(
                        user,
                        "Task assigned",
                        "You were assigned task \"" + task.getTitle() + "\"",
                        "TASK_ASSIGNED"
                );
            }
        }
        taskAssigneeRepository.saveAll(assignments);
        if (!notifyIds.isEmpty()) {
            activityLogService.log(actor, "TASK", task.getId(), "TASK_ASSIGNED",
                    "Assigned to user IDs " + notifyIds);
        }
    }

    private void validateAssigneeIds(List<Long> assigneeIds) {
        if (new HashSet<>(assigneeIds).size() != assigneeIds.size()) {
            throw new BadRequestException("Assignee IDs must be unique");
        }
    }

    private boolean isEmployeeTransitionAllowed(TaskStatus from, TaskStatus to) {
        return (from == TaskStatus.PENDING && to == TaskStatus.IN_PROGRESS)
                || (from == TaskStatus.IN_PROGRESS && to == TaskStatus.UNDER_REVIEW);
    }

    private void ensureCanView(User actor, Task task) {
        String role = actor.getRole().getName();
        if (role.equals("SUPER_ADMIN") || role.equals("ADMIN")) {
            return;
        }
        if (role.equals("PROJECT_MANAGER")) {
            ensureCanManageProject(actor, task.getProject());
            return;
        }
        if (role.equals("EMPLOYEE")
                && taskAssigneeRepository.existsByTask_IdAndUser_Id(task.getId(), actor.getId())) {
            return;
        }
        throw new ForbiddenException("You cannot access this task");
    }

    private void ensureCanManageProject(User actor, Project project) {
        String role = actor.getRole().getName();
        if (role.equals("SUPER_ADMIN") || role.equals("ADMIN")) {
            return;
        }
        if (role.equals("PROJECT_MANAGER")
                && project.getProjectManager() != null
                && project.getProjectManager().getId().equals(actor.getId())) {
            return;
        }
        throw new ForbiddenException("You can only manage tasks in projects assigned to you");
    }

    private void recordStatusChange(
            Task task,
            TaskStatus fromStatus,
            TaskStatus toStatus,
            String comment,
            User actor
    ) {
        TaskStatusHistory history = new TaskStatusHistory();
        history.setTask(task);
        history.setChangedBy(actor);
        history.setFromStatus(fromStatus);
        history.setToStatus(toStatus);
        history.setComment(comment);
        taskStatusHistoryRepository.save(history);
    }

    private void recalculateProjectCompletion(Long projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
        List<Task> projectTasks = taskRepository.findByProject_Id(projectId);
        if (projectTasks.isEmpty()) {
            project.setCompletionPercentage((byte) 0);
        } else {
            long completed = projectTasks.stream()
                    .filter(task -> task.getStatus() == TaskStatus.COMPLETED)
                    .count();
            project.setCompletionPercentage((byte) Math.round(completed * 100.0 / projectTasks.size()));
        }
        projectRepository.save(project);
    }

    private TaskResponse toResponse(Task task) {
        return taskMapper.toResponse(task, taskAssigneeRepository.findByTask_Id(task.getId()));
    }

    private Task getTask(Long id) {
        return taskRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Task not found"));
    }

    private Project getProject(Long id) {
        return projectRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Project not found"));
    }

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private User getUserById(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
