package com.manasvi.project_management_backend.controller;

import com.manasvi.project_management_backend.dto.TaskRequest;
import com.manasvi.project_management_backend.dto.TaskResponse;
import com.manasvi.project_management_backend.dto.CommentRequest;
import com.manasvi.project_management_backend.dto.CommentResponse;
import com.manasvi.project_management_backend.dto.TaskAttachmentResponse;
import com.manasvi.project_management_backend.dto.TaskReviewRequest;
import com.manasvi.project_management_backend.dto.TaskStatusUpdateRequest;
import com.manasvi.project_management_backend.dto.TaskStatusHistoryResponse;
import com.manasvi.project_management_backend.service.TaskAttachmentService;
import com.manasvi.project_management_backend.service.CommentService;
import com.manasvi.project_management_backend.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.DeleteMapping;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {
    private final TaskService taskService;
    private final TaskAttachmentService taskAttachmentService;
    private final CommentService commentService;

    public TaskController(
            TaskService taskService,
            TaskAttachmentService taskAttachmentService,
            CommentService commentService
    ) {
        this.taskService = taskService;
        this.taskAttachmentService = taskAttachmentService;
        this.commentService = commentService;
    }

    @GetMapping("/{taskId}/comments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROJECT_MANAGER', 'EMPLOYEE')")
    public List<CommentResponse> findComments(
            @PathVariable Long taskId,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return commentService.findTaskComments(taskId, principal.getUsername());
    }

    @PostMapping("/{taskId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROJECT_MANAGER', 'EMPLOYEE')")
    public CommentResponse addComment(
            @PathVariable Long taskId,
            @Valid @RequestBody CommentRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return commentService.addTaskComment(taskId, request, principal.getUsername());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROJECT_MANAGER', 'EMPLOYEE')")
    public List<TaskResponse> findAll(@AuthenticationPrincipal UserDetails principal) {
        return taskService.findAll(principal.getUsername());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROJECT_MANAGER', 'EMPLOYEE')")
    public TaskResponse findById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return taskService.findById(id, principal.getUsername());
    }

    @GetMapping("/{id}/status-history")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROJECT_MANAGER', 'EMPLOYEE')")
    public List<TaskStatusHistoryResponse> findStatusHistory(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return taskService.findStatusHistory(id, principal.getUsername());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROJECT_MANAGER')")
    public TaskResponse create(
            @Valid @RequestBody TaskRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return taskService.create(request, principal.getUsername());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROJECT_MANAGER')")
    public TaskResponse update(
            @PathVariable Long id,
            @Valid @RequestBody TaskRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return taskService.update(id, request, principal.getUsername());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROJECT_MANAGER')")
    public void delete(@PathVariable Long id, @AuthenticationPrincipal UserDetails principal) {
        taskService.delete(id, principal.getUsername());
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public TaskResponse updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody TaskStatusUpdateRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return taskService.updateStatus(id, request, principal.getUsername());
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('PROJECT_MANAGER')")
    public TaskResponse approve(@PathVariable Long id, @AuthenticationPrincipal UserDetails principal) {
        return taskService.approve(id, principal.getUsername());
    }

    @PostMapping("/{id}/request-changes")
    @PreAuthorize("hasRole('PROJECT_MANAGER')")
    public TaskResponse requestChanges(
            @PathVariable Long id,
            @Valid @RequestBody TaskReviewRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return taskService.requestChanges(id, request, principal.getUsername());
    }

    @PostMapping("/{taskId}/attachments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('EMPLOYEE')")
    public TaskAttachmentResponse uploadAttachment(
            @PathVariable Long taskId,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserDetails principal
    ) throws IOException {
        return taskAttachmentService.upload(taskId, file, principal.getUsername());
    }

    @GetMapping("/{taskId}/attachments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER', 'PROJECT_MANAGER', 'EMPLOYEE')")
    public List<TaskAttachmentResponse> findAttachments(
            @PathVariable Long taskId,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return taskAttachmentService.findByTask(taskId, principal.getUsername());
    }

    @GetMapping("/{taskId}/attachments/{attachmentId}/download")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER', 'PROJECT_MANAGER', 'EMPLOYEE')")
    public ResponseEntity<Resource> downloadAttachment(
            @PathVariable Long taskId,
            @PathVariable Long attachmentId,
            @AuthenticationPrincipal UserDetails principal
    ) {
        TaskAttachmentService.DownloadableAttachment attachment =
                taskAttachmentService.download(taskId, attachmentId, principal.getUsername());
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(attachment.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(attachment.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(attachment.resource());
    }
}
