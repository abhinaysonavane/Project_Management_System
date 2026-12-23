package com.manasvi.project_management_backend.service;

import com.manasvi.project_management_backend.dto.ActivityLogResponse;
import com.manasvi.project_management_backend.entity.ActivityLog;
import com.manasvi.project_management_backend.entity.Project;
import com.manasvi.project_management_backend.entity.Role;
import com.manasvi.project_management_backend.entity.Task;
import com.manasvi.project_management_backend.entity.TaskAssignee;
import com.manasvi.project_management_backend.entity.User;
import com.manasvi.project_management_backend.exception.ForbiddenException;
import com.manasvi.project_management_backend.repository.ActivityLogRepository;
import com.manasvi.project_management_backend.repository.MilestoneRepository;
import com.manasvi.project_management_backend.repository.ProjectMemberRepository;
import com.manasvi.project_management_backend.repository.ProjectRepository;
import com.manasvi.project_management_backend.repository.TaskAssigneeRepository;
import com.manasvi.project_management_backend.repository.TaskRepository;
import com.manasvi.project_management_backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ActivityLogServiceTest {
    @Mock private ActivityLogRepository activityLogRepository;
    @Mock private UserRepository userRepository;
    @Mock private ProjectRepository projectRepository;
    @Mock private ProjectMemberRepository projectMemberRepository;
    @Mock private TaskRepository taskRepository;
    @Mock private TaskAssigneeRepository taskAssigneeRepository;
    @Mock private MilestoneRepository milestoneRepository;
    @InjectMocks private ActivityLogService activityLogService;

    @Test
    void adminCanFilterActivityByProjectTaskAndActor() {
        User admin = user(1L, "ADMIN", "Admin User");
        ActivityLog log = log(10L, admin, "PROJECT", 3L, "PROJECT_UPDATED");
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        when(activityLogRepository.findAll(any(org.springframework.data.domain.Sort.class)))
                .thenReturn(List.of(log));
        when(taskRepository.findAllById(Set.of())).thenReturn(List.of());
        when(milestoneRepository.findAllById(Set.of())).thenReturn(List.of());

        List<ActivityLogResponse> result =
                activityLogService.findAll(3L, null, 1L, "admin@example.com");

        assertEquals(1, result.size());
        assertEquals(3L, result.get(0).projectId());
        assertEquals("Admin User", result.get(0).userName());
        assertEquals(List.of(), activityLogService.findAll(4L, null, null, "admin@example.com"));
        assertEquals(List.of(), activityLogService.findAll(null, 10L, null, "admin@example.com"));
        verify(activityLogRepository, org.mockito.Mockito.times(3))
                .findAll(any(org.springframework.data.domain.Sort.class));
    }

    @Test
    void projectManagerOnlySeesEventsFromAssignedProjects() {
        User manager = user(7L, "PROJECT_MANAGER", "Manager User");
        Project assignedProject = project(3L);
        Task assignedTask = task(15L, assignedProject);
        ActivityLog taskActivity = log(1L, manager, "TASK", 15L, "TASK_STATUS_CHANGED");
        ActivityLog otherProject = log(2L, manager, "PROJECT", 4L, "PROJECT_UPDATED");
        when(userRepository.findByEmail("manager@example.com")).thenReturn(Optional.of(manager));
        when(activityLogRepository.findAll(any(org.springframework.data.domain.Sort.class)))
                .thenReturn(List.of(taskActivity, otherProject));
        when(taskRepository.findAllById(Set.of(15L))).thenReturn(List.of(assignedTask));
        when(milestoneRepository.findAllById(Set.of())).thenReturn(List.of());
        when(projectRepository.findByProjectManager_Id(7L)).thenReturn(List.of(assignedProject));

        List<ActivityLogResponse> result =
                activityLogService.findAll(null, null, null, "manager@example.com");

        assertEquals(1, result.size());
        assertEquals("TASK_STATUS_CHANGED", result.get(0).action());
        assertEquals(3L, result.get(0).projectId());
    }

    @Test
    void employeeSeesOwnAndAssignedTaskActivityOnly() {
        User employee = user(9L, "EMPLOYEE", "Employee User");
        User manager = eventUser(7L, "Manager User");
        Project project = project(3L);
        Task assignedTask = task(15L, project);
        TaskAssignee assignment = new TaskAssignee();
        assignment.setTask(assignedTask);
        ActivityLog ownEvent = log(1L, employee, "USER", 9L, "USER_UPDATED");
        ActivityLog assignedEvent = log(2L, manager, "TASK", 15L, "TASK_STATUS_CHANGED");
        ActivityLog unrelatedEvent = log(3L, manager, "PROJECT", 4L, "PROJECT_UPDATED");
        when(userRepository.findByEmail("employee@example.com")).thenReturn(Optional.of(employee));
        when(activityLogRepository.findAll(any(org.springframework.data.domain.Sort.class)))
                .thenReturn(List.of(ownEvent, assignedEvent, unrelatedEvent));
        when(taskRepository.findAllById(Set.of(15L))).thenReturn(List.of(assignedTask));
        when(milestoneRepository.findAllById(Set.of())).thenReturn(List.of());
        when(projectMemberRepository.findByUser_Id(9L)).thenReturn(List.of());
        when(taskAssigneeRepository.findByUser_Id(9L)).thenReturn(List.of(assignment));

        List<ActivityLogResponse> result =
                activityLogService.findAll(null, null, null, "employee@example.com");

        assertEquals(List.of("USER_UPDATED", "TASK_STATUS_CHANGED"),
                result.stream().map(ActivityLogResponse::action).toList());
    }

    @Test
    void unknownRoleCannotReadActivity() {
        User user = user(2L, "AUDITOR", "Unknown User");
        when(userRepository.findByEmail("auditor@example.com")).thenReturn(Optional.of(user));

        assertThrows(ForbiddenException.class,
                () -> activityLogService.findAll(null, null, null, "auditor@example.com"));
    }

    private User user(Long id, String roleName, String name) {
        User user = new User();
        user.setId(id);
        user.setEmail(switch (roleName) {
            case "PROJECT_MANAGER" -> "manager@example.com";
            case "EMPLOYEE" -> "employee@example.com";
            case "ADMIN" -> "admin@example.com";
            default -> "auditor@example.com";
        });
        String[] parts = name.split(" ", 2);
        user.setFirstName(parts[0]);
        user.setLastName(parts[1]);
        Role role = org.mockito.Mockito.mock(Role.class);
        when(role.getName()).thenReturn(roleName);
        user.setRole(role);
        return user;
    }

    private User eventUser(Long id, String name) {
        User user = new User();
        user.setId(id);
        String[] parts = name.split(" ", 2);
        user.setFirstName(parts[0]);
        user.setLastName(parts[1]);
        return user;
    }

    private Project project(Long id) {
        Project project = new Project();
        project.setId(id);
        return project;
    }

    private Task task(Long id, Project project) {
        Task task = new Task();
        task.setId(id);
        task.setProject(project);
        return task;
    }

    private ActivityLog log(Long id, User user, String entityType, Long entityId, String action) {
        ActivityLog log = new ActivityLog();
        log.setId(id);
        log.setUser(user);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setAction(action);
        return log;
    }
}
