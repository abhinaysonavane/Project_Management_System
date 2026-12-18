package com.manasvi.project_management_backend.service;

import com.manasvi.project_management_backend.dto.MilestoneCompletionRequest;
import com.manasvi.project_management_backend.dto.MilestoneRequest;
import com.manasvi.project_management_backend.dto.MilestoneResponse;
import com.manasvi.project_management_backend.entity.Milestone;
import com.manasvi.project_management_backend.entity.Project;
import com.manasvi.project_management_backend.entity.Role;
import com.manasvi.project_management_backend.entity.User;
import com.manasvi.project_management_backend.exception.BadRequestException;
import com.manasvi.project_management_backend.exception.ForbiddenException;
import com.manasvi.project_management_backend.repository.MilestoneRepository;
import com.manasvi.project_management_backend.repository.ProjectMemberRepository;
import com.manasvi.project_management_backend.repository.ProjectRepository;
import com.manasvi.project_management_backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MilestoneServiceTest {
    @Mock private MilestoneRepository milestoneRepository;
    @Mock private ProjectRepository projectRepository;
    @Mock private ProjectMemberRepository projectMemberRepository;
    @Mock private UserRepository userRepository;
    @Mock private ActivityLogService activityLogService;
    @InjectMocks private MilestoneService milestoneService;

    @Test
    void adminCanCreateUpdateCompleteAndDeleteMilestone() {
        User admin = user(1L, "ADMIN");
        Project project = project(3L, null);
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        when(projectRepository.findById(3L)).thenReturn(Optional.of(project));
        when(milestoneRepository.save(any(Milestone.class))).thenAnswer(invocation -> {
            Milestone milestone = invocation.getArgument(0);
            milestone.setId(8L);
            return milestone;
        });
        when(milestoneRepository.findByIdAndProject_Id(8L, 3L)).thenAnswer(invocation -> {
            Milestone milestone = new Milestone();
            milestone.setId(8L);
            milestone.setProject(project);
            milestone.setName("Release");
            return Optional.of(milestone);
        });

        MilestoneResponse created = milestoneService.create(
                3L, new MilestoneRequest(" Release ", "First version", LocalDate.parse("2026-12-30")),
                "admin@example.com"
        );
        MilestoneResponse completed = milestoneService.updateCompletion(
                3L, 8L, new MilestoneCompletionRequest(true), "admin@example.com"
        );
        milestoneService.update(3L, 8L, new MilestoneRequest("Release 2", null, null), "admin@example.com");
        milestoneService.delete(3L, 8L, "admin@example.com");

        assertEquals("Release", created.name());
        assertTrue(completed.completed());
        verify(milestoneRepository).delete(any(Milestone.class));
        verify(activityLogService).log(admin, "MILESTONE", 8L, "MILESTONE_CREATED", "Release");
        verify(activityLogService).log(admin, "MILESTONE", 8L, "MILESTONE_COMPLETED", "Release");
        verify(activityLogService).log(admin, "MILESTONE", 8L, "MILESTONE_UPDATED", "Release 2");
    }

    @Test
    void assignedEmployeeCanReadMilestonesButCannotCreate() {
        User employee = user(9L, "EMPLOYEE");
        Project project = project(3L, null);
        when(userRepository.findByEmail("employee@example.com")).thenReturn(Optional.of(employee));
        when(projectRepository.findById(3L)).thenReturn(Optional.of(project));
        when(projectMemberRepository.existsByProject_IdAndUser_Id(3L, 9L)).thenReturn(true);
        when(milestoneRepository.findByProject_IdOrderByDueDateAsc(3L)).thenReturn(List.of());

        assertEquals(List.of(), milestoneService.findAll(3L, "employee@example.com"));
        assertThrows(ForbiddenException.class, () -> milestoneService.create(
                3L, new MilestoneRequest("Release", null, null), "employee@example.com"));
        verify(milestoneRepository, never()).save(any());
    }

    @Test
    void projectManagerCanManageOnlyAssignedProjectMilestones() {
        User manager = user(7L, "PROJECT_MANAGER");
        Project assigned = project(3L, manager);
        when(userRepository.findByEmail("manager@example.com")).thenReturn(Optional.of(manager));
        when(projectRepository.findById(3L)).thenReturn(Optional.of(assigned));
        when(milestoneRepository.findByProject_IdOrderByDueDateAsc(3L)).thenReturn(List.of());

        assertEquals(List.of(), milestoneService.findAll(3L, "manager@example.com"));
        when(projectRepository.findById(4L)).thenReturn(Optional.of(project(4L, null)));
        assertThrows(ForbiddenException.class, () -> milestoneService.create(
                4L, new MilestoneRequest("Release", null, null), "manager@example.com"));
    }

    @Test
    void blankMilestoneNameIsRejected() {
        User admin = user(1L, "ADMIN");
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        when(projectRepository.findById(3L)).thenReturn(Optional.of(project(3L, null)));

        assertThrows(BadRequestException.class, () -> milestoneService.create(
                3L, new MilestoneRequest("  ", null, null), "admin@example.com"));
        verify(milestoneRepository, never()).save(any());
    }

    private User user(Long id, String roleName) {
        User user = new User();
        user.setId(id);
        user.setEmail(roleName.toLowerCase() + "@example.com");
        Role role = org.mockito.Mockito.mock(Role.class);
        when(role.getName()).thenReturn(roleName);
        user.setRole(role);
        return user;
    }

    private Project project(Long id, User manager) {
        Project project = new Project();
        project.setId(id);
        project.setProjectManager(manager);
        return project;
    }
}
