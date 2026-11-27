package com.manasvi.project_management_backend.service;

import com.manasvi.project_management_backend.dto.ProjectRequest;
import com.manasvi.project_management_backend.dto.ProjectResponse;
import com.manasvi.project_management_backend.dto.UserResponse;
import com.manasvi.project_management_backend.entity.Department;
import com.manasvi.project_management_backend.entity.Project;
import com.manasvi.project_management_backend.entity.ProjectMember;
import com.manasvi.project_management_backend.entity.ProjectMemberId;
import com.manasvi.project_management_backend.entity.User;
import com.manasvi.project_management_backend.exception.BadRequestException;
import com.manasvi.project_management_backend.exception.ForbiddenException;
import com.manasvi.project_management_backend.exception.ResourceNotFoundException;
import com.manasvi.project_management_backend.mapper.ProjectMapper;
import com.manasvi.project_management_backend.mapper.UserMapper;
import com.manasvi.project_management_backend.repository.DepartmentRepository;
import com.manasvi.project_management_backend.repository.ProjectMemberRepository;
import com.manasvi.project_management_backend.repository.ProjectRepository;
import com.manasvi.project_management_backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ProjectService {
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final ProjectMapper projectMapper;
    private final UserMapper userMapper;
    private final NotificationService notificationService;
    private final ActivityLogService activityLogService;

    public ProjectService(
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            DepartmentRepository departmentRepository,
            UserRepository userRepository,
            ProjectMapper projectMapper,
            UserMapper userMapper,
            NotificationService notificationService,
            ActivityLogService activityLogService
    ) {
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.projectMapper = projectMapper;
        this.userMapper = userMapper;
        this.notificationService = notificationService;
        this.activityLogService = activityLogService;
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> findAll(String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        List<Project> projects = switch (actor.getRole().getName()) {
            case "SUPER_ADMIN", "ADMIN" -> projectRepository.findAll();
            case "PROJECT_MANAGER" -> projectRepository.findByProjectManager_Id(actor.getId());
            case "EMPLOYEE" -> projectRepository.findAllForMember(actor.getId());
            default -> throw new ForbiddenException("You cannot view projects");
        };
        return projects.stream().map(projectMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ProjectResponse findById(Long id, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        Project project = getProject(id);
        ensureCanView(actor, project);
        return projectMapper.toResponse(project);
    }

    @Transactional
    public ProjectResponse create(ProjectRequest request, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        ensureAdministrator(actor);
        validateDateRange(request.startDate(), request.endDate());

        Project project = new Project();
        projectMapper.updateEntity(project, request);
        project.setDepartment(request.departmentId() == null ? null : getDepartment(request.departmentId()));
        project.setProjectManager(request.projectManagerId() == null ? null : getProjectManager(request.projectManagerId()));
        project.setCreatedBy(actor);
        project.setCompletionPercentage((byte) 0);

        Project saved = projectRepository.save(project);
        if (saved.getProjectManager() != null) {
            notificationService.create(
                    saved.getProjectManager(),
                    "Project assigned",
                    "You are the project manager for " + saved.getName(),
                    "PROJECT_ASSIGNED"
            );
        }
        activityLogService.log(actor, "PROJECT", saved.getId(), "PROJECT_CREATED", saved.getName());
        return projectMapper.toResponse(saved);
    }

    @Transactional
    public ProjectResponse update(Long id, ProjectRequest request, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        Project project = getProject(id);
        validateDateRange(request.startDate(), request.endDate());

        String actorRole = actor.getRole().getName();
        if (actorRole.equals("PROJECT_MANAGER")) {
            ensureProjectManager(actor, project);
            if (request.projectManagerId() != null && !request.projectManagerId().equals(actor.getId())) {
                throw new ForbiddenException("Project managers cannot reassign project ownership");
            }
        } else {
            ensureAdministrator(actor);
            project.setDepartment(request.departmentId() == null ? null : getDepartment(request.departmentId()));
            User previousManager = project.getProjectManager();
            User newManager = request.projectManagerId() == null ? null : getProjectManager(request.projectManagerId());
            project.setProjectManager(newManager);
            if (newManager != null && (previousManager == null || !previousManager.getId().equals(newManager.getId()))) {
                notificationService.create(
                        newManager,
                        "Project assigned",
                        "You are the project manager for " + request.name(),
                        "PROJECT_ASSIGNED"
                );
            }
        }

        projectMapper.updateEntity(project, request);
        Project saved = projectRepository.save(project);
        activityLogService.log(actor, "PROJECT", saved.getId(), "PROJECT_UPDATED", saved.getName());
        return projectMapper.toResponse(saved);
    }

    @Transactional
    public void delete(Long id, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        ensureAdministrator(actor);
        projectRepository.delete(getProject(id));
        activityLogService.log(actor, "PROJECT", id, "PROJECT_DELETED", null);
    }

    @Transactional
    public ProjectResponse addMember(Long projectId, Long userId, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        Project project = getProject(projectId);
        ensureCanManageTeam(actor, project);
        User member = getUserById(userId);
        if (!member.isActive() || !member.getRole().getName().equals("EMPLOYEE")) {
            throw new BadRequestException("Only active employees can be added to a project");
        }
        if (projectMemberRepository.existsByProject_IdAndUser_Id(projectId, userId)) {
            throw new BadRequestException("The employee is already a project member");
        }

        ProjectMember projectMember = new ProjectMember();
        projectMember.setId(new ProjectMemberId(projectId, userId));
        projectMember.setProject(project);
        projectMember.setUser(member);
        projectMemberRepository.save(projectMember);
        notificationService.create(
                member,
                "Project assignment",
                "You were added to project " + project.getName(),
                "PROJECT_MEMBER_ADDED"
        );
        activityLogService.log(actor, "PROJECT", projectId, "PROJECT_MEMBER_ADDED", member.getEmail());
        return projectMapper.toResponse(project);
    }

    @Transactional
    public ProjectResponse removeMember(Long projectId, Long userId, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        Project project = getProject(projectId);
        ensureCanManageTeam(actor, project);
        if (!projectMemberRepository.existsByProject_IdAndUser_Id(projectId, userId)) {
            throw new ResourceNotFoundException("Project member not found");
        }
        projectMemberRepository.deleteByProject_IdAndUser_Id(projectId, userId);
        activityLogService.log(actor, "PROJECT", projectId, "PROJECT_MEMBER_REMOVED", userId.toString());
        return projectMapper.toResponse(project);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> findMembers(Long projectId, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        Project project = getProject(projectId);
        ensureCanManageTeam(actor, project);
        return projectMemberRepository.findByProject_Id(projectId).stream()
                .map(ProjectMember::getUser)
                .map(userMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UserResponse> findAvailableMembers(Long projectId, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        Project project = getProject(projectId);
        ensureCanManageTeam(actor, project);
        Set<Long> currentMemberIds = projectMemberRepository.findByProject_Id(projectId).stream()
                .map(member -> member.getUser().getId())
                .collect(Collectors.toSet());
        return userRepository.findByRole_NameIn(Set.of("EMPLOYEE")).stream()
                .filter(User::isActive)
                .filter(user -> !currentMemberIds.contains(user.getId()))
                .map(userMapper::toResponse)
                .toList();
    }

    private void ensureCanView(User actor, Project project) {
        String role = actor.getRole().getName();
        if (role.equals("SUPER_ADMIN") || role.equals("ADMIN")) {
            return;
        }
        if (role.equals("PROJECT_MANAGER")) {
            ensureProjectManager(actor, project);
            return;
        }
        if (role.equals("EMPLOYEE")
                && projectMemberRepository.existsByProject_IdAndUser_Id(project.getId(), actor.getId())) {
            return;
        }
        throw new ForbiddenException("You cannot access this project");
    }

    private void ensureCanManageTeam(User actor, Project project) {
        if (actor.getRole().getName().equals("SUPER_ADMIN") || actor.getRole().getName().equals("ADMIN")) {
            return;
        }
        if (actor.getRole().getName().equals("PROJECT_MANAGER")) {
            ensureProjectManager(actor, project);
            return;
        }
        throw new ForbiddenException("You cannot manage this project's team");
    }

    private void ensureAdministrator(User actor) {
        if (!actor.getRole().getName().equals("SUPER_ADMIN") && !actor.getRole().getName().equals("ADMIN")) {
            throw new ForbiddenException("Administrator access is required");
        }
    }

    private void ensureProjectManager(User actor, Project project) {
        if (project.getProjectManager() == null || !project.getProjectManager().getId().equals(actor.getId())) {
            throw new ForbiddenException("You can only manage projects assigned to you");
        }
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new BadRequestException("Project end date cannot be before its start date");
        }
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

    private Department getDepartment(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
    }

    private User getProjectManager(Long id) {
        User user = getUserById(id);
        if (!user.isActive() || !user.getRole().getName().equals("PROJECT_MANAGER")) {
            throw new BadRequestException("The assigned user is not an active project manager");
        }
        return user;
    }
}
