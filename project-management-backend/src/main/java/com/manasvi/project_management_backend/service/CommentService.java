package com.manasvi.project_management_backend.service;

import com.manasvi.project_management_backend.dto.CommentRequest;
import com.manasvi.project_management_backend.dto.CommentResponse;
import com.manasvi.project_management_backend.entity.Comment;
import com.manasvi.project_management_backend.entity.Project;
import com.manasvi.project_management_backend.entity.Task;
import com.manasvi.project_management_backend.entity.User;
import com.manasvi.project_management_backend.exception.BadRequestException;
import com.manasvi.project_management_backend.exception.ForbiddenException;
import com.manasvi.project_management_backend.exception.ResourceNotFoundException;
import com.manasvi.project_management_backend.repository.CommentRepository;
import com.manasvi.project_management_backend.repository.ProjectRepository;
import com.manasvi.project_management_backend.repository.TaskAssigneeRepository;
import com.manasvi.project_management_backend.repository.TaskRepository;
import com.manasvi.project_management_backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CommentService {
    private final CommentRepository commentRepository;
    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final TaskAssigneeRepository taskAssigneeRepository;
    private final UserRepository userRepository;
    private final ActivityLogService activityLogService;

    public CommentService(
            CommentRepository commentRepository,
            TaskRepository taskRepository,
            ProjectRepository projectRepository,
            TaskAssigneeRepository taskAssigneeRepository,
            UserRepository userRepository,
            ActivityLogService activityLogService
    ) {
        this.commentRepository = commentRepository;
        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.taskAssigneeRepository = taskAssigneeRepository;
        this.userRepository = userRepository;
        this.activityLogService = activityLogService;
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> findTaskComments(Long taskId, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        Task task = getTask(taskId);
        ensureCanAccessTask(actor, task);
        return commentRepository.findByTask_IdOrderByCreatedAtAsc(taskId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public CommentResponse addTaskComment(Long taskId, CommentRequest request, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        Task task = getTask(taskId);
        ensureCanAccessTask(actor, task);
        Comment comment = new Comment();
        comment.setTask(task);
        comment.setUser(actor);
        comment.setContent(requireContent(request.content()));
        Comment saved = commentRepository.save(comment);
        activityLogService.log(actor, "TASK", taskId, "TASK_COMMENT_ADDED", actor.getEmail());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> findProjectComments(Long projectId, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        Project project = getProject(projectId);
        ensureCanAccessProjectComments(actor, project);
        return commentRepository.findByProject_IdOrderByCreatedAtAsc(projectId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public CommentResponse addProjectComment(Long projectId, CommentRequest request, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        Project project = getProject(projectId);
        ensureCanAccessProjectComments(actor, project);
        Comment comment = new Comment();
        comment.setProject(project);
        comment.setUser(actor);
        comment.setContent(requireContent(request.content()));
        Comment saved = commentRepository.save(comment);
        activityLogService.log(actor, "PROJECT", projectId, "PROJECT_COMMENT_ADDED", actor.getEmail());
        return toResponse(saved);
    }

    private void ensureCanAccessTask(User actor, Task task) {
        String role = actor.getRole().getName();
        if (role.equals("SUPER_ADMIN") || role.equals("ADMIN")) {
            return;
        }
        if (role.equals("PROJECT_MANAGER")
                && task.getProject().getProjectManager() != null
                && task.getProject().getProjectManager().getId().equals(actor.getId())) {
            return;
        }
        if (role.equals("EMPLOYEE")
                && taskAssigneeRepository.existsByTask_IdAndUser_Id(task.getId(), actor.getId())) {
            return;
        }
        throw new ForbiddenException("You cannot access comments for this task");
    }

    private void ensureCanAccessProjectComments(User actor, Project project) {
        String role = actor.getRole().getName();
        if (role.equals("SUPER_ADMIN") || role.equals("ADMIN")) {
            return;
        }
        if (role.equals("PROJECT_MANAGER")
                && project.getProjectManager() != null
                && project.getProjectManager().getId().equals(actor.getId())) {
            return;
        }
        throw new ForbiddenException("You cannot access comments for this project");
    }

    private String requireContent(String content) {
        if (content == null || content.isBlank()) {
            throw new BadRequestException("Comment cannot be blank");
        }
        return content.trim();
    }

    private CommentResponse toResponse(Comment comment) {
        User author = comment.getUser();
        return new CommentResponse(
                comment.getId(),
                comment.getTask() == null ? null : comment.getTask().getId(),
                comment.getProject() == null ? null : comment.getProject().getId(),
                comment.getContent(),
                author.getId(),
                author.getFirstName() + " " + author.getLastName(),
                author.getRole().getName(),
                comment.getCreatedAt()
        );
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
}
