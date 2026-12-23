package com.manasvi.project_management_backend.controller;

import com.manasvi.project_management_backend.dto.MilestoneCompletionRequest;
import com.manasvi.project_management_backend.dto.MilestoneRequest;
import com.manasvi.project_management_backend.dto.MilestoneResponse;
import com.manasvi.project_management_backend.service.MilestoneService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/milestones")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROJECT_MANAGER', 'EMPLOYEE')")
public class ProjectMilestoneController {
    private final MilestoneService milestoneService;

    public ProjectMilestoneController(MilestoneService milestoneService) {
        this.milestoneService = milestoneService;
    }

    @GetMapping
    public List<MilestoneResponse> findAll(
            @PathVariable Long projectId,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return milestoneService.findAll(projectId, principal.getUsername());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MilestoneResponse create(
            @PathVariable Long projectId,
            @Valid @RequestBody MilestoneRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return milestoneService.create(projectId, request, principal.getUsername());
    }

    @PutMapping("/{milestoneId}")
    public MilestoneResponse update(
            @PathVariable Long projectId,
            @PathVariable Long milestoneId,
            @Valid @RequestBody MilestoneRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return milestoneService.update(projectId, milestoneId, request, principal.getUsername());
    }

    @PatchMapping("/{milestoneId}/completion")
    public MilestoneResponse updateCompletion(
            @PathVariable Long projectId,
            @PathVariable Long milestoneId,
            @Valid @RequestBody MilestoneCompletionRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return milestoneService.updateCompletion(projectId, milestoneId, request, principal.getUsername());
    }

    @PatchMapping("/{milestoneId}")
    public MilestoneResponse patchCompletion(
            @PathVariable Long projectId,
            @PathVariable Long milestoneId,
            @Valid @RequestBody MilestoneCompletionRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return milestoneService.updateCompletion(projectId, milestoneId, request, principal.getUsername());
    }

    @DeleteMapping("/{milestoneId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable Long projectId,
            @PathVariable Long milestoneId,
            @AuthenticationPrincipal UserDetails principal
    ) {
        milestoneService.delete(projectId, milestoneId, principal.getUsername());
    }
}
