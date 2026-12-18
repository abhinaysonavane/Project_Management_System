package com.manasvi.project_management_backend.service;

import com.manasvi.project_management_backend.dto.CommentRequest;
import com.manasvi.project_management_backend.dto.CommentResponse;
import com.manasvi.project_management_backend.entity.Project;
import com.manasvi.project_management_backend.entity.Role;
import com.manasvi.project_management_backend.entity.Task;
import com.manasvi.project_management_backend.entity.User;
import com.manasvi.project_management_backend.exception.BadRequestException;
import com.manasvi.project_management_backend.exception.ForbiddenException;
import com.manasvi.project_management_backend.repository.CommentRepository;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommentServiceTest {
    @Mock private CommentRepository commentRepository;
    @Mock private TaskRepository taskRepository;
    @Mock private ProjectRepository projectRepository;
    @Mock private TaskAssigneeRepository taskAssigneeRepository;
    @Mock private UserRepository userRepository;
    @Mock private ActivityLogService activityLogService;
    @InjectMocks private CommentService commentService;

    @Test
    void assignedEmployeeCanPostAndViewTaskComments() {
        User employee = user(4L, "EMPLOYEE");
        Project project = project(3L, null);
        Task task = task(8L, project);
        when(userRepository.findByEmail("employee@example.com")).thenReturn(Optional.of(employee));
        when(taskRepository.findById(8L)).thenReturn(Optional.of(task));
        when(taskAssigneeRepository.existsByTask_IdAndUser_Id(8L, 4L)).thenReturn(true);
        when(commentRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(commentRepository.findByTask_IdOrderByCreatedAtAsc(8L)).thenReturn(List.of());

        CommentResponse saved = commentService.addTaskComment(8L, new CommentRequest("  Looks good  "), "employee@example.com");
        List<CommentResponse> comments = commentService.findTaskComments(8L, "employee@example.com");

        assertEquals(8L, saved.taskId());
        assertEquals("Looks good", saved.content());
        assertEquals(List.of(), comments);
        verify(activityLogService).log(employee, "TASK", 8L, "TASK_COMMENT_ADDED", employee.getEmail());
    }

    @Test
    void employeeCannotPostCommentToProject() {
        User employee = user(4L, "EMPLOYEE");
        Project project = project(3L, null);
        when(userRepository.findByEmail("employee@example.com")).thenReturn(Optional.of(employee));
        when(projectRepository.findById(3L)).thenReturn(Optional.of(project));

        assertThrows(ForbiddenException.class, () -> commentService.addProjectComment(
                3L, new CommentRequest("Hello"), "employee@example.com"));
        verify(commentRepository, never()).save(any());
    }

    @Test
    void managerCanCommentOnlyOnAssignedProject() {
        User manager = user(7L, "PROJECT_MANAGER");
        Project project = project(3L, manager);
        when(userRepository.findByEmail("manager@example.com")).thenReturn(Optional.of(manager));
        when(projectRepository.findById(3L)).thenReturn(Optional.of(project));
        when(commentRepository.findByProject_IdOrderByCreatedAtAsc(3L)).thenReturn(List.of());

        assertEquals(List.of(), commentService.findProjectComments(3L, "manager@example.com"));
        verify(commentRepository).findByProject_IdOrderByCreatedAtAsc(3L);
    }

    @Test
    void unassignedEmployeeCannotViewTaskComments() {
        User employee = user(4L, "EMPLOYEE");
        Task task = task(8L, project(3L, null));
        when(userRepository.findByEmail("employee@example.com")).thenReturn(Optional.of(employee));
        when(taskRepository.findById(8L)).thenReturn(Optional.of(task));
        when(taskAssigneeRepository.existsByTask_IdAndUser_Id(8L, 4L)).thenReturn(false);

        assertThrows(ForbiddenException.class,
                () -> commentService.findTaskComments(8L, "employee@example.com"));
        verify(commentRepository, never()).findByTask_IdOrderByCreatedAtAsc(8L);
    }

    @Test
    void blankCommentIsRejected() {
        User employee = user(4L, "EMPLOYEE");
        Task task = task(8L, project(3L, null));
        when(userRepository.findByEmail("employee@example.com")).thenReturn(Optional.of(employee));
        when(taskRepository.findById(8L)).thenReturn(Optional.of(task));
        when(taskAssigneeRepository.existsByTask_IdAndUser_Id(8L, 4L)).thenReturn(true);

        assertThrows(BadRequestException.class, () -> commentService.addTaskComment(
                8L, new CommentRequest("   "), "employee@example.com"));
        verify(commentRepository, never()).save(any());
    }

    @Test
    void managerCannotCommentOnAnotherManagersProject() {
        User manager = user(7L, "PROJECT_MANAGER");
        User otherManager = new User();
        otherManager.setId(10L);
        Project project = project(3L, otherManager);
        when(userRepository.findByEmail("manager@example.com")).thenReturn(Optional.of(manager));
        when(projectRepository.findById(3L)).thenReturn(Optional.of(project));

        assertThrows(ForbiddenException.class, () -> commentService.addProjectComment(
                3L, new CommentRequest("Not allowed"), "manager@example.com"));
        verify(commentRepository, never()).save(any());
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
        task.setProject(project);
        return task;
    }
}
