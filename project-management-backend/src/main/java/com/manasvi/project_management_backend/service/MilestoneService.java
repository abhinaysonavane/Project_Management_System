package com.manasvi.project_management_backend.service;

import com.manasvi.project_management_backend.dto.MilestoneCompletionRequest;
import com.manasvi.project_management_backend.dto.MilestoneRequest;
import com.manasvi.project_management_backend.dto.MilestoneResponse;
import com.manasvi.project_management_backend.entity.Milestone;
import com.manasvi.project_management_backend.entity.Project;
import com.manasvi.project_management_backend.entity.User;
import com.manasvi.project_management_backend.exception.BadRequestException;
import com.manasvi.project_management_backend.exception.ForbiddenException;
import com.manasvi.project_management_backend.exception.ResourceNotFoundException;
import com.manasvi.project_management_backend.repository.MilestoneRepository;
import com.manasvi.project_management_backend.repository.ProjectMemberRepository;
import com.manasvi.project_management_backend.repository.ProjectRepository;
import com.manasvi.project_management_backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class MilestoneService {
    private final MilestoneRepository milestoneRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final ActivityLogService activityLogService;

    public MilestoneService(
            MilestoneRepository milestoneRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            UserRepository userRepository,
            ActivityLogService activityLogService
    ) {
        this.milestoneRepository = milestoneRepository;
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.userRepository = userRepository;
        this.activityLogService = activityLogService;
    }

    @Transactional(readOnly = true)
    public List<MilestoneResponse> findAll(Long projectId, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        Project project = getProject(projectId);
        ensureCanRead(actor, project);
        return milestoneRepository.findByProject_IdOrderByDueDateAsc(projectId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public MilestoneResponse create(Long projectId, MilestoneRequest request, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        Project project = getProject(projectId);
        ensureCanWrite(actor, project);
        Milestone milestone = new Milestone();
        milestone.setProject(project);
        applyRequest(milestone, request);
        Milestone saved = milestoneRepository.save(milestone);
        activityLogService.log(actor, "MILESTONE", saved.getId(), "MILESTONE_CREATED", saved.getName());
        return toResponse(saved);
    }

    @Transactional
    public MilestoneResponse update(
            Long projectId,
            Long milestoneId,
            MilestoneRequest request,
            String actorEmail
    ) {
        User actor = getUserByEmail(actorEmail);
        Project project = getProject(projectId);
        ensureCanWrite(actor, project);
        Milestone milestone = getMilestone(projectId, milestoneId);
        applyRequest(milestone, request);
        Milestone saved = milestoneRepository.save(milestone);
        activityLogService.log(actor, "MILESTONE", saved.getId(), "MILESTONE_UPDATED", saved.getName());
        return toResponse(saved);
    }

    @Transactional
    public MilestoneResponse updateCompletion(
            Long projectId,
            Long milestoneId,
            MilestoneCompletionRequest request,
            String actorEmail
    ) {
        User actor = getUserByEmail(actorEmail);
        Project project = getProject(projectId);
        ensureCanWrite(actor, project);
        Milestone milestone = getMilestone(projectId, milestoneId);
        boolean wasCompleted = milestone.getCompletedAt() != null;
        if (wasCompleted != request.completed()) {
            milestone.setCompletedAt(request.completed() ? LocalDateTime.now() : null);
            Milestone saved = milestoneRepository.save(milestone);
            activityLogService.log(
                    actor,
                    "MILESTONE",
                    saved.getId(),
                    request.completed() ? "MILESTONE_COMPLETED" : "MILESTONE_REOPENED",
                    saved.getName()
            );
        }
        return toResponse(milestone);
    }

    @Transactional
    public void delete(Long projectId, Long milestoneId, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        Project project = getProject(projectId);
        ensureCanWrite(actor, project);
        Milestone milestone = getMilestone(projectId, milestoneId);
        milestoneRepository.delete(milestone);
        activityLogService.log(actor, "MILESTONE", milestoneId, "MILESTONE_DELETED", milestone.getName());
    }

    private void applyRequest(Milestone milestone, MilestoneRequest request) {
        if (request.name() == null || request.name().isBlank()) {
            throw new BadRequestException("Milestone name cannot be blank");
        }
        if (request.name().trim().length() > 200) {
            throw new BadRequestException("Milestone name cannot exceed 200 characters");
        }
        milestone.setName(request.name().trim());
        milestone.setDescription(request.description() == null || request.description().isBlank()
                ? null
                : request.description().trim());
        milestone.setDueDate(request.dueDate());
    }

    private void ensureCanRead(User actor, Project project) {
        String role = actor.getRole().getName();
        if (role.equals("SUPER_ADMIN") || role.equals("ADMIN")) {
            return;
        }
        if (role.equals("PROJECT_MANAGER")
                && project.getProjectManager() != null
                && project.getProjectManager().getId().equals(actor.getId())) {
            return;
        }
        if (role.equals("EMPLOYEE")
                && projectMemberRepository.existsByProject_IdAndUser_Id(project.getId(), actor.getId())) {
            return;
        }
        throw new ForbiddenException("You cannot access milestones for this project");
    }

    private void ensureCanWrite(User actor, Project project) {
        String role = actor.getRole().getName();
        if (role.equals("SUPER_ADMIN") || role.equals("ADMIN")) {
            return;
        }
        if (role.equals("PROJECT_MANAGER")
                && project.getProjectManager() != null
                && project.getProjectManager().getId().equals(actor.getId())) {
            return;
        }
        throw new ForbiddenException("You cannot manage milestones for this project");
    }

    private MilestoneResponse toResponse(Milestone milestone) {
        return new MilestoneResponse(
                milestone.getId(),
                milestone.getProject().getId(),
                milestone.getName(),
                milestone.getDescription(),
                milestone.getDueDate(),
                milestone.getCompletedAt() != null,
                milestone.getCompletedAt(),
                milestone.getCreatedAt(),
                milestone.getUpdatedAt()
        );
    }

    private Milestone getMilestone(Long projectId, Long milestoneId) {
        return milestoneRepository.findByIdAndProject_Id(milestoneId, projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Milestone not found"));
    }

    private Project getProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
    }

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
