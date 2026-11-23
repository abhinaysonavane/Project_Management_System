package com.manasvi.project_management_backend.controller;

import com.manasvi.project_management_backend.dto.TaskRequest;
import com.manasvi.project_management_backend.dto.TaskResponse;
import com.manasvi.project_management_backend.dto.TaskReviewRequest;
import com.manasvi.project_management_backend.dto.TaskStatusUpdateRequest;
import com.manasvi.project_management_backend.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {
    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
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
}
