package com.manasvi.project_management_backend.service;

import com.manasvi.project_management_backend.dto.TaskResponse;
import com.manasvi.project_management_backend.dto.TaskReviewRequest;
import com.manasvi.project_management_backend.dto.TaskStatusUpdateRequest;
import com.manasvi.project_management_backend.dto.TaskStatusHistoryResponse;
import com.manasvi.project_management_backend.entity.Project;
import com.manasvi.project_management_backend.entity.Role;
import com.manasvi.project_management_backend.entity.Task;
import com.manasvi.project_management_backend.entity.TaskAssignee;
import com.manasvi.project_management_backend.entity.TaskStatus;
import com.manasvi.project_management_backend.entity.TaskStatusHistory;
import com.manasvi.project_management_backend.entity.User;
import com.manasvi.project_management_backend.exception.BadRequestException;
import com.manasvi.project_management_backend.mapper.TaskMapper;
import com.manasvi.project_management_backend.repository.ProjectMemberRepository;
import com.manasvi.project_management_backend.repository.ProjectRepository;
import com.manasvi.project_management_backend.repository.TaskAssigneeRepository;
import com.manasvi.project_management_backend.repository.TaskRepository;
import com.manasvi.project_management_backend.repository.TaskStatusHistoryRepository;
import com.manasvi.project_management_backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {
    @Mock
    private TaskRepository taskRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TaskAssigneeRepository taskAssigneeRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private TaskStatusHistoryRepository taskStatusHistoryRepository;

    @Mock
    private TaskMapper taskMapper;

    @Mock
    private NotificationService notificationService;

    @Mock
    private ActivityLogService activityLogService;

    @InjectMocks
    private TaskService taskService;

    @Test
    void assignedEmployeeCanReadTaskStatusHistoryWithActorAndRemarks() {
        User employee = userWithRole(9L, "EMPLOYEE");
        employee.setFirstName("Ada");
        employee.setLastName("Employee");
        Task task = new Task();
        task.setId(11L);
        TaskStatusHistory change = new TaskStatusHistory();
        change.setId(21L);
        change.setTask(task);
        change.setChangedBy(employee);
        change.setFromStatus(TaskStatus.PENDING);
        change.setToStatus(TaskStatus.IN_PROGRESS);
        change.setComment("Started work");
        when(userRepository.findByEmail("employee@example.com")).thenReturn(Optional.of(employee));
        when(taskRepository.findById(11L)).thenReturn(Optional.of(task));
        when(taskAssigneeRepository.existsByTask_IdAndUser_Id(11L, 9L)).thenReturn(true);
        when(taskStatusHistoryRepository.findByTask_IdOrderByCreatedAtAsc(11L)).thenReturn(List.of(change));

        List<TaskStatusHistoryResponse> history =
                taskService.findStatusHistory(11L, "employee@example.com");

        assertEquals(1, history.size());
        assertEquals(TaskStatus.PENDING, history.get(0).fromStatus());
        assertEquals(TaskStatus.IN_PROGRESS, history.get(0).toStatus());
        assertEquals("Ada Employee", history.get(0).changedByName());
        assertEquals("Started work", history.get(0).comment());
    }

    @Test
    void unassignedEmployeeCannotReadTaskStatusHistory() {
        User employee = userWithRole(9L, "EMPLOYEE");
        Task task = new Task();
        task.setId(11L);
        when(userRepository.findByEmail("employee@example.com")).thenReturn(Optional.of(employee));
        when(taskRepository.findById(11L)).thenReturn(Optional.of(task));
        when(taskAssigneeRepository.existsByTask_IdAndUser_Id(11L, 9L)).thenReturn(false);

        assertThrows(com.manasvi.project_management_backend.exception.ForbiddenException.class,
                () -> taskService.findStatusHistory(11L, "employee@example.com"));
        verify(taskStatusHistoryRepository, never()).findByTask_IdOrderByCreatedAtAsc(11L);
    }

    @Test
    void requestingChangesReturnsTaskToInProgressAndRecordsFeedback() {
        User manager = userWithRole(7L, "PROJECT_MANAGER");
        Project project = new Project();
        project.setId(3L);
        project.setProjectManager(manager);
        Task task = new Task();
        task.setId(11L);
        task.setTitle("Prepare report");
        task.setProject(project);
        task.setStatus(TaskStatus.UNDER_REVIEW);
        task.setProgressPercent((byte) 100);
        User employee = new User();
        employee.setId(9L);
        employee.setRole(org.mockito.Mockito.mock(Role.class));
        TaskAssignee assignee = new TaskAssignee();
        assignee.setUser(employee);
        TaskResponse response = new TaskResponse(
                11L, 3L, "Prepare report", null, TaskStatus.IN_PROGRESS, null,
                null, null, (byte) 100, false, List.of(9L), null, null
        );

        when(userRepository.findByEmail("manager@example.com")).thenReturn(Optional.of(manager));
        when(taskRepository.findById(11L)).thenReturn(Optional.of(task));
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(projectRepository.findById(3L)).thenReturn(Optional.of(project));
        when(taskRepository.findByProject_Id(3L)).thenReturn(List.of(task));
        when(taskAssigneeRepository.findByTask_Id(11L)).thenReturn(List.of(assignee));
        when(taskMapper.toResponse(eq(task), anyList())).thenReturn(response);

        TaskResponse result = taskService.requestChanges(
                11L,
                new TaskReviewRequest("Please include the missing test results"),
                "manager@example.com"
        );

        assertEquals(TaskStatus.IN_PROGRESS, task.getStatus());
        assertNull(task.getCompletedAt());
        assertEquals(TaskStatus.IN_PROGRESS, result.status());
        ArgumentCaptor<TaskStatusHistory> history = ArgumentCaptor.forClass(TaskStatusHistory.class);
        verify(taskStatusHistoryRepository).save(history.capture());
        assertEquals(TaskStatus.UNDER_REVIEW, history.getValue().getFromStatus());
        assertEquals(TaskStatus.IN_PROGRESS, history.getValue().getToStatus());
        assertEquals("Please include the missing test results", history.getValue().getComment());
        verify(notificationService).create(
                employee,
                "Changes requested",
                "Changes were requested for \"Prepare report\": Please include the missing test results",
                "TASK_REVIEW_RESULT"
        );
    }

    @Test
    void employeeCannotSkipReviewAndCompleteTheirTask() {
        User employee = userWithRole(9L, "EMPLOYEE");
        Task task = new Task();
        task.setId(11L);
        task.setStatus(TaskStatus.IN_PROGRESS);
        when(userRepository.findByEmail("employee@example.com")).thenReturn(Optional.of(employee));
        when(taskRepository.findById(11L)).thenReturn(Optional.of(task));
        when(taskAssigneeRepository.existsByTask_IdAndUser_Id(11L, 9L)).thenReturn(true);

        assertThrows(BadRequestException.class, () -> taskService.updateStatus(
                11L,
                new TaskStatusUpdateRequest(TaskStatus.COMPLETED, 100),
                "employee@example.com"
        ));

        verify(taskRepository, never()).save(any(Task.class));
        verify(taskStatusHistoryRepository, never()).save(any(TaskStatusHistory.class));
    }

    @Test
    void approvingTaskSetsCompletionTimeAndRecalculatesProjectPercentage() {
        User manager = userWithRole(7L, "PROJECT_MANAGER");
        Project project = new Project();
        project.setId(3L);
        project.setProjectManager(manager);
        Task task = new Task();
        task.setId(11L);
        task.setTitle("Prepare report");
        task.setProject(project);
        task.setStatus(TaskStatus.UNDER_REVIEW);
        TaskResponse response = new TaskResponse(
                11L, 3L, "Prepare report", null, TaskStatus.COMPLETED, null,
                null, null, (byte) 100, false, List.of(), null, null
        );
        when(userRepository.findByEmail("manager@example.com")).thenReturn(Optional.of(manager));
        when(taskRepository.findById(11L)).thenReturn(Optional.of(task));
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(projectRepository.findById(3L)).thenReturn(Optional.of(project));
        when(taskRepository.findByProject_Id(3L)).thenReturn(List.of(task));
        when(taskAssigneeRepository.findByTask_Id(11L)).thenReturn(List.of());
        when(taskMapper.toResponse(eq(task), anyList())).thenReturn(response);

        TaskResponse result = taskService.approve(11L, "manager@example.com");

        assertEquals(TaskStatus.COMPLETED, task.getStatus());
        assertNotNull(task.getCompletedAt());
        assertEquals((byte) 100, project.getCompletionPercentage());
        assertEquals(TaskStatus.COMPLETED, result.status());
        verify(taskStatusHistoryRepository).save(any(TaskStatusHistory.class));
    }

    private User userWithRole(Long id, String roleName) {
        User user = new User();
        user.setId(id);
        user.setEmail(roleName.equals("PROJECT_MANAGER")
                ? "manager@example.com"
                : "employee@example.com");
        Role role = org.mockito.Mockito.mock(Role.class);
        when(role.getName()).thenReturn(roleName);
        user.setRole(role);
        return user;
    }
}
