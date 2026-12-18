package com.manasvi.project_management_backend.service;

import com.manasvi.project_management_backend.dto.DailyWorkUpdateRequest;
import com.manasvi.project_management_backend.dto.DailyWorkUpdateResponse;
import com.manasvi.project_management_backend.entity.DailyWorkUpdate;
import com.manasvi.project_management_backend.entity.Project;
import com.manasvi.project_management_backend.entity.Role;
import com.manasvi.project_management_backend.entity.Task;
import com.manasvi.project_management_backend.entity.User;
import com.manasvi.project_management_backend.exception.BadRequestException;
import com.manasvi.project_management_backend.exception.ForbiddenException;
import com.manasvi.project_management_backend.repository.DailyWorkUpdateRepository;
import com.manasvi.project_management_backend.repository.TaskAssigneeRepository;
import com.manasvi.project_management_backend.repository.TaskRepository;
import com.manasvi.project_management_backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DailyWorkUpdateServiceTest {
    @Mock private DailyWorkUpdateRepository updateRepository;
    @Mock private TaskRepository taskRepository;
    @Mock private TaskAssigneeRepository taskAssigneeRepository;
    @Mock private UserRepository userRepository;
    @Mock private ActivityLogService activityLogService;
    @InjectMocks private DailyWorkUpdateService dailyWorkUpdateService;

    @Test
    void assignedEmployeeCanCreateDailyUpdateAndActivityIsLogged() {
        User employee = user(4L, "EMPLOYEE");
        Task task = task(8L, project(3L, null));
        when(userRepository.findByEmail("employee@example.com")).thenReturn(Optional.of(employee));
        when(taskRepository.findById(8L)).thenReturn(Optional.of(task));
        when(taskAssigneeRepository.existsByTask_IdAndUser_Id(8L, 4L)).thenReturn(true);
        when(updateRepository.save(any(DailyWorkUpdate.class))).thenAnswer(invocation -> invocation.getArgument(0));
        DailyWorkUpdateRequest request = new DailyWorkUpdateRequest(
                8L, LocalDate.parse("2026-12-18"), new BigDecimal("6.50"), "Implemented feature", 55
        );

        DailyWorkUpdateResponse result = dailyWorkUpdateService.create(request, "employee@example.com");

        assertEquals(8L, result.taskId());
        assertEquals(3L, result.projectId());
        ArgumentCaptor<DailyWorkUpdate> saved = ArgumentCaptor.forClass(DailyWorkUpdate.class);
        verify(updateRepository).save(saved.capture());
        assertEquals(new BigDecimal("6.50"), saved.getValue().getHoursWorked());
        assertEquals((byte) 55, saved.getValue().getProgressPercent());
        verify(activityLogService).log(employee, "TASK", 8L, "DAILY_WORK_UPDATE_CREATED",
                "2026-12-18: Task");
    }

    @Test
    void employeeCannotCreateUpdateForUnassignedTask() {
        User employee = user(4L, "EMPLOYEE");
        when(userRepository.findByEmail("employee@example.com")).thenReturn(Optional.of(employee));
        when(taskRepository.findById(8L)).thenReturn(Optional.of(task(8L, project(3L, null))));
        when(taskAssigneeRepository.existsByTask_IdAndUser_Id(8L, 4L)).thenReturn(false);

        assertThrows(ForbiddenException.class, () -> dailyWorkUpdateService.create(
                new DailyWorkUpdateRequest(8L, LocalDate.now(), BigDecimal.ONE, "Work", null),
                "employee@example.com"
        ));
        verify(updateRepository, never()).save(any());
    }

    @Test
    void employeeCanOnlyReadOwnUpdates() {
        User employee = user(4L, "EMPLOYEE");
        when(userRepository.findByEmail("employee@example.com")).thenReturn(Optional.of(employee));
        when(updateRepository.search(4L, null, null, null, null)).thenReturn(List.of());

        assertEquals(List.of(), dailyWorkUpdateService.find(null, null, null, null, null, "employee@example.com"));
        verify(updateRepository).search(4L, null, null, null, null);
        assertThrows(ForbiddenException.class, () -> dailyWorkUpdateService.find(
                9L, null, null, null, null, "employee@example.com"));
    }

    @Test
    void managerSeesOnlyUpdatesForTheirProjects() {
        User manager = user(7L, "PROJECT_MANAGER");
        Task managedTask = task(8L, project(3L, manager));
        User otherManager = new User();
        otherManager.setId(10L);
        Task otherTask = task(9L, project(5L, otherManager));
        DailyWorkUpdate managed = update(managedTask, user(4L, "EMPLOYEE"));
        User otherEmployee = new User();
        otherEmployee.setId(6L);
        DailyWorkUpdate other = update(otherTask, otherEmployee);
        when(userRepository.findByEmail("manager@example.com")).thenReturn(Optional.of(manager));
        when(updateRepository.search(null, null, null, null, null)).thenReturn(List.of(managed, other));

        List<DailyWorkUpdateResponse> result = dailyWorkUpdateService.find(
                null, null, null, null, null, "manager@example.com");

        assertEquals(1, result.size());
        assertEquals(8L, result.get(0).taskId());
    }

    @Test
    void dailyUpdateRejectsHoursOutsideSchemaLimit() {
        User employee = user(4L, "EMPLOYEE");
        Task task = task(8L, project(3L, null));
        when(userRepository.findByEmail("employee@example.com")).thenReturn(Optional.of(employee));
        when(taskRepository.findById(8L)).thenReturn(Optional.of(task));
        when(taskAssigneeRepository.existsByTask_IdAndUser_Id(8L, 4L)).thenReturn(true);

        assertThrows(BadRequestException.class, () -> dailyWorkUpdateService.create(
                new DailyWorkUpdateRequest(
                        8L, LocalDate.now(), new BigDecimal("24.01"), "Work", null
                ),
                "employee@example.com"
        ));
        verify(updateRepository, never()).save(any());
    }

    @Test
    void invalidDateRangeIsRejectedWhenFiltering() {
        User manager = new User();
        manager.setId(7L);
        manager.setEmail("manager@example.com");
        when(userRepository.findByEmail("manager@example.com")).thenReturn(Optional.of(manager));

        assertThrows(BadRequestException.class, () -> dailyWorkUpdateService.find(
                null,
                null,
                null,
                LocalDate.parse("2026-12-19"),
                LocalDate.parse("2026-12-18"),
                "manager@example.com"
        ));
    }

    private DailyWorkUpdate update(Task task, User user) {
        DailyWorkUpdate update = new DailyWorkUpdate();
        update.setId(task.getId());
        update.setTask(task);
        update.setUser(user);
        update.setWorkDate(LocalDate.parse("2026-12-18"));
        update.setDescription("Work");
        return update;
    }

    private User user(Long id, String roleName) {
        User user = new User();
        user.setId(id);
        user.setEmail(roleName.equals("PROJECT_MANAGER") ? "manager@example.com" : "employee@example.com");
        user.setFirstName("Test");
        user.setLastName(roleName);
        Role role = org.mockito.Mockito.mock(Role.class);
        when(role.getName()).thenReturn(roleName);
        user.setRole(role);
        return user;
    }

    private Project project(Long id, User manager) {
        Project project = new Project();
        project.setId(id);
        project.setName("Project");
        project.setProjectManager(manager);
        return project;
    }

    private Task task(Long id, Project project) {
        Task task = new Task();
        task.setId(id);
        task.setTitle("Task");
        task.setProject(project);
        return task;
    }
}
