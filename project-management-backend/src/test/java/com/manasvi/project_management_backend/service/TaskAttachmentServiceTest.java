package com.manasvi.project_management_backend.service;

import com.manasvi.project_management_backend.dto.TaskAttachmentResponse;
import com.manasvi.project_management_backend.entity.Project;
import com.manasvi.project_management_backend.entity.Role;
import com.manasvi.project_management_backend.entity.Task;
import com.manasvi.project_management_backend.entity.TaskAttachment;
import com.manasvi.project_management_backend.entity.User;
import com.manasvi.project_management_backend.exception.BadRequestException;
import com.manasvi.project_management_backend.exception.ForbiddenException;
import com.manasvi.project_management_backend.repository.TaskAssigneeRepository;
import com.manasvi.project_management_backend.repository.TaskAttachmentRepository;
import com.manasvi.project_management_backend.repository.TaskRepository;
import com.manasvi.project_management_backend.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TaskAttachmentServiceTest {
    private final TaskAttachmentRepository attachmentRepository = mock(TaskAttachmentRepository.class);
    private final TaskRepository taskRepository = mock(TaskRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final TaskAssigneeRepository taskAssigneeRepository = mock(TaskAssigneeRepository.class);

    @TempDir
    Path tempDirectory;

    private TaskAttachmentService service;

    @BeforeEach
    void setUp() {
        service = new TaskAttachmentService(
                attachmentRepository,
                taskRepository,
                userRepository,
                taskAssigneeRepository,
                tempDirectory.toString()
        );
    }

    @Test
    void uploadValidatesExtensionAndMimeTypeBeforeWriting() {
        User employee = userWithRole(9L, "EMPLOYEE");
        Task task = taskWithId(11L);
        when(userRepository.findByEmail("employee@example.com")).thenReturn(Optional.of(employee));
        when(taskRepository.findById(11L)).thenReturn(Optional.of(task));
        when(taskAssigneeRepository.existsByTask_IdAndUser_Id(11L, 9L)).thenReturn(true);

        MockMultipartFile unsupportedExtension = new MockMultipartFile(
                "file", "report.gif", "image/gif", new byte[]{1}
        );
        MockMultipartFile wrongMimeType = new MockMultipartFile(
                "file", "report.pdf", "image/png", new byte[]{1}
        );
        MockMultipartFile emptyFile = new MockMultipartFile(
                "file", "empty.pdf", "application/pdf", new byte[0]
        );

        assertThrows(BadRequestException.class, () -> service.upload(11L, unsupportedExtension, "employee@example.com"));
        assertThrows(BadRequestException.class, () -> service.upload(11L, wrongMimeType, "employee@example.com"));
        assertThrows(BadRequestException.class, () -> service.upload(11L, emptyFile, "employee@example.com"));
        verify(attachmentRepository, never()).save(any(TaskAttachment.class));
    }

    @Test
    void uploadAcceptsSupportedFormatsAndPersistsTheirMetadata() throws Exception {
        User employee = userWithRole(9L, "EMPLOYEE");
        employee.setFirstName("Ada");
        employee.setLastName("Lovelace");
        Task task = taskWithId(11L);
        byte[] contents = new byte[]{1, 2, 3};
        String[][] formats = {
                {"pdf", "application/pdf"},
                {"jpg", "image/jpeg"},
                {"jpeg", "image/jpeg"},
                {"png", "image/png"},
                {"docx", TaskAttachmentService.DOCX_CONTENT_TYPE}
        };
        when(userRepository.findByEmail("employee@example.com")).thenReturn(Optional.of(employee));
        when(taskRepository.findById(11L)).thenReturn(Optional.of(task));
        when(taskAssigneeRepository.existsByTask_IdAndUser_Id(11L, 9L)).thenReturn(true);
        when(attachmentRepository.save(any(TaskAttachment.class))).thenAnswer(invocation -> {
            TaskAttachment saved = invocation.getArgument(0);
            saved.setId(42L);
            return saved;
        });

        List<TaskAttachmentResponse> responses = new ArrayList<>();
        for (String[] format : formats) {
            String extension = format[0];
            String contentType = format[1];
            MockMultipartFile file = new MockMultipartFile(
                    "file", "report." + extension, contentType, contents
            );
            responses.add(service.upload(11L, file, "employee@example.com"));
        }

        var metadata = org.mockito.ArgumentCaptor.forClass(TaskAttachment.class);
        verify(attachmentRepository, org.mockito.Mockito.times(formats.length)).save(metadata.capture());
        for (int index = 0; index < formats.length; index++) {
            TaskAttachment saved = metadata.getAllValues().get(index);
            assertEquals(42L, responses.get(index).id());
            assertEquals("report." + formats[index][0], responses.get(index).fileName());
            assertEquals("Ada Lovelace", responses.get(index).uploadedBy());
            assertEquals(task, saved.getTask());
            assertEquals(employee, saved.getUploadedBy());
            assertEquals(formats[index][1], saved.getContentType());
            assertEquals(contents.length, saved.getFileSize());
            assertTrue(saved.getStoredFileName().endsWith("." + formats[index][0]));
            assertArrayEquals(contents, Files.readAllBytes(Path.of(saved.getFilePath())));
        }
    }

    @Test
    void administratorsAndAssignedProjectManagerCanDownload() throws Exception {
        Path attachmentPath = tempDirectory.resolve("download.docx");
        Files.write(attachmentPath, new byte[]{7});
        for (String roleName : new String[]{"MANAGER", "PROJECT_MANAGER", "ADMIN", "SUPER_ADMIN"}) {
            Long userId = roleName.hashCode() * 1L;
            User actor = userWithRole(userId, roleName);
            Task task = taskWithId(11L);
            if (roleName.equals("PROJECT_MANAGER") || roleName.equals("MANAGER")) {
                task.getProject().setProjectManager(actor);
            }
            TaskAttachment attachment = attachmentAt(attachmentPath);
            when(userRepository.findByEmail(roleName + "@example.com")).thenReturn(Optional.of(actor));
            when(taskRepository.findById(11L)).thenReturn(Optional.of(task));
            when(attachmentRepository.findByIdAndTask_Id(42L, 11L)).thenReturn(Optional.of(attachment));

            var download = service.download(11L, 42L, roleName + "@example.com");

            assertEquals("report.pdf", download.fileName());
            assertEquals("application/pdf", download.contentType());
            assertEquals(1, download.resource().contentLength());
        }
    }

    @Test
    void unassignedEmployeeCannotDownload() throws Exception {
        Path attachmentPath = tempDirectory.resolve("download.docx");
        Files.write(attachmentPath, new byte[]{7});
        User employee = userWithRole(9L, "EMPLOYEE");
        when(userRepository.findByEmail("employee@example.com")).thenReturn(Optional.of(employee));
        when(taskRepository.findById(11L)).thenReturn(Optional.of(taskWithId(11L)));

        assertThrows(ForbiddenException.class, () -> service.download(11L, 42L, "employee@example.com"));
        verify(attachmentRepository, never()).findByIdAndTask_Id(42L, 11L);
    }

    private TaskAttachment attachmentAt(Path path) {
        TaskAttachment attachment = new TaskAttachment();
        attachment.setId(42L);
        attachment.setOriginalFileName("report.pdf");
        attachment.setFilePath(path.toString());
        attachment.setContentType("application/pdf");
        return attachment;
    }

    private Task taskWithId(Long id) {
        Task task = new Task();
        task.setId(id);
        Project project = new Project();
        project.setId(3L);
        task.setProject(project);
        return task;
    }

    private User userWithRole(Long id, String roleName) {
        User user = new User();
        user.setId(id);
        user.setEmail(roleName + "@example.com");
        Role role = mock(Role.class);
        when(role.getName()).thenReturn(roleName);
        user.setRole(role);
        return user;
    }
}
