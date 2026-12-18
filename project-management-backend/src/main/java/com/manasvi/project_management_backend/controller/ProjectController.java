package com.manasvi.project_management_backend.controller;

import com.manasvi.project_management_backend.dto.ProjectRequest;
import com.manasvi.project_management_backend.dto.ProjectResponse;
import com.manasvi.project_management_backend.dto.CommentRequest;
import com.manasvi.project_management_backend.dto.CommentResponse;
import com.manasvi.project_management_backend.dto.UserResponse;
import com.manasvi.project_management_backend.service.ProjectService;
import com.manasvi.project_management_backend.service.CommentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {
    private final ProjectService projectService;
    private final CommentService commentService;

    public ProjectController(ProjectService projectService, CommentService commentService) {
        this.projectService = projectService;
        this.commentService = commentService;
    }

    @GetMapping("/{projectId}/comments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROJECT_MANAGER')")
    public List<CommentResponse> findComments(
            @PathVariable Long projectId,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return commentService.findProjectComments(projectId, principal.getUsername());
    }

    @PostMapping("/{projectId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROJECT_MANAGER')")
    public CommentResponse addComment(
            @PathVariable Long projectId,
            @Valid @RequestBody CommentRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return commentService.addProjectComment(projectId, request, principal.getUsername());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROJECT_MANAGER', 'EMPLOYEE')")
    public List<ProjectResponse> findAll(@AuthenticationPrincipal UserDetails principal) {
        return projectService.findAll(principal.getUsername());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROJECT_MANAGER', 'EMPLOYEE')")
    public ProjectResponse findById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return projectService.findById(id, principal.getUsername());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public ProjectResponse create(
            @Valid @RequestBody ProjectRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return projectService.create(request, principal.getUsername());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROJECT_MANAGER')")
    public ProjectResponse update(
            @PathVariable Long id,
            @Valid @RequestBody ProjectRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return projectService.update(id, request, principal.getUsername());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public void delete(@PathVariable Long id, @AuthenticationPrincipal UserDetails principal) {
        projectService.delete(id, principal.getUsername());
    }

    @PostMapping("/{projectId}/members/{userId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROJECT_MANAGER')")
    public ProjectResponse addMember(
            @PathVariable Long projectId,
            @PathVariable Long userId,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return projectService.addMember(projectId, userId, principal.getUsername());
    }

    @DeleteMapping("/{projectId}/members/{userId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROJECT_MANAGER')")
    public ProjectResponse removeMember(
            @PathVariable Long projectId,
            @PathVariable Long userId,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return projectService.removeMember(projectId, userId, principal.getUsername());
    }

    @GetMapping("/{projectId}/members")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROJECT_MANAGER')")
    public List<UserResponse> findMembers(
            @PathVariable Long projectId,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return projectService.findMembers(projectId, principal.getUsername());
    }

    @GetMapping("/{projectId}/available-members")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROJECT_MANAGER')")
    public List<UserResponse> findAvailableMembers(
            @PathVariable Long projectId,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return projectService.findAvailableMembers(projectId, principal.getUsername());
    }
}
