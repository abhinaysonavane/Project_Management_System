package com.manasvi.project_management_backend.service;

import com.manasvi.project_management_backend.dto.ProjectDocumentResponse;
import com.manasvi.project_management_backend.entity.Project;
import com.manasvi.project_management_backend.entity.ProjectDocument;
import com.manasvi.project_management_backend.entity.Role;
import com.manasvi.project_management_backend.entity.User;
import com.manasvi.project_management_backend.exception.BadRequestException;
import com.manasvi.project_management_backend.exception.ForbiddenException;
import com.manasvi.project_management_backend.repository.ProjectDocumentRepository;
import com.manasvi.project_management_backend.repository.ProjectMemberRepository;
import com.manasvi.project_management_backend.repository.ProjectRepository;
import com.manasvi.project_management_backend.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProjectDocumentServiceTest {
    private final ProjectDocumentRepository documentRepository = org.mockito.Mockito.mock(ProjectDocumentRepository.class);
    private final ProjectRepository projectRepository = org.mockito.Mockito.mock(ProjectRepository.class);
    private final ProjectMemberRepository projectMemberRepository = org.mockito.Mockito.mock(ProjectMemberRepository.class);
    private final UserRepository userRepository = org.mockito.Mockito.mock(UserRepository.class);

    @TempDir
    Path tempDirectory;

    private ActivityLogService activityLogService;
    private ProjectDocumentService service;

    @BeforeEach
    void setUp() {
        activityLogService = org.mockito.Mockito.mock(ActivityLogService.class);
        service = new ProjectDocumentService(
                documentRepository,
                projectRepository,
                projectMemberRepository,
                userRepository,
                activityLogService,
                tempDirectory.toString()
        );
    }

    @Test
    void uploadListDownloadAndDeleteProjectDocument() throws Exception {
        User manager = user(7L, "PROJECT_MANAGER");
        manager.setFirstName("Ada");
        manager.setLastName("Manager");
        Project project = project(3L, manager);
        byte[] contents = new byte[]{1, 2, 3};
        when(userRepository.findByEmail("project_manager@example.com")).thenReturn(Optional.of(manager));
        when(projectRepository.findById(3L)).thenReturn(Optional.of(project));
        when(documentRepository.save(any(ProjectDocument.class))).thenAnswer(invocation -> {
            ProjectDocument saved = invocation.getArgument(0);
            saved.setId(42L);
            return saved;
        });
        when(documentRepository.findByProject_IdOrderByCreatedAtDesc(3L)).thenAnswer(invocation -> {
            ProjectDocument document = documentAt(42L, project, manager, tempDirectory.resolve("3").resolve("stored.pdf"));
            return List.of(document);
        });
        when(documentRepository.findByIdAndProject_Id(42L, 3L)).thenAnswer(invocation -> Optional.of(
                documentAt(42L, project, manager, findStoredPath())
        ));

        ProjectDocumentResponse response = service.upload(
                3L,
                new MockMultipartFile("file", "design.pdf", "application/pdf", contents),
                "project_manager@example.com"
        );
        ProjectDocumentResponse listed = service.findAll(3L, "project_manager@example.com").get(0);
        var download = service.download(3L, 42L, "project_manager@example.com");

        assertEquals(42L, response.id());
        assertEquals("design.pdf", response.fileName());
        assertEquals("Ada Manager", listed.uploadedBy());
        assertArrayEquals(contents, download.resource().getInputStream().readAllBytes());
        service.delete(3L, 42L, "project_manager@example.com");
        verify(documentRepository).delete(any(ProjectDocument.class));
        verify(activityLogService).log(manager, "PROJECT", 3L, "PROJECT_DOCUMENT_UPLOADED", "design.pdf");
        verify(activityLogService).log(manager, "PROJECT", 3L, "PROJECT_DOCUMENT_DELETED", "design.pdf");
    }

    @Test
    void employeeCanReadAssignedProjectButCannotUpload() throws Exception {
        User employee = user(9L, "EMPLOYEE");
        Project project = project(3L, null);
        when(userRepository.findByEmail("employee@example.com")).thenReturn(Optional.of(employee));
        when(projectRepository.findById(3L)).thenReturn(Optional.of(project));
        when(projectMemberRepository.existsByProject_IdAndUser_Id(3L, 9L)).thenReturn(true);

        assertThrows(ForbiddenException.class, () -> service.upload(
                3L,
                new MockMultipartFile("file", "design.pdf", "application/pdf", new byte[]{1}),
                "employee@example.com"
        ));
        service.findAll(3L, "employee@example.com");
        verify(documentRepository, never()).save(any());
        verify(documentRepository).findByProject_IdOrderByCreatedAtDesc(3L);
    }

    @Test
    void invalidFileExtensionAndMimeTypeAreRejected() {
        User admin = user(1L, "ADMIN");
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        when(projectRepository.findById(3L)).thenReturn(Optional.of(project(3L, null)));

        assertThrows(BadRequestException.class, () -> service.upload(
                3L, new MockMultipartFile("file", "bad.exe", "application/octet-stream", new byte[]{1}),
                "admin@example.com"));
        assertThrows(BadRequestException.class, () -> service.upload(
                3L, new MockMultipartFile("file", "image.png", "image/jpeg", new byte[]{1}),
                "admin@example.com"));
        assertThrows(BadRequestException.class, () -> service.upload(
                3L,
                new MockMultipartFile(
                        "file",
                        "large.pdf",
                        "application/pdf",
                        new byte[10 * 1024 * 1024 + 1]
                ),
                "admin@example.com"));
        verify(documentRepository, never()).save(any());
    }

    private Path findStoredPath() throws Exception {
        try (var files = Files.walk(tempDirectory)) {
            return files.filter(Files::isRegularFile).findFirst().orElseThrow();
        }
    }

    private ProjectDocument documentAt(Long id, Project project, User uploader, Path path) {
        ProjectDocument document = new ProjectDocument();
        document.setId(id);
        document.setProject(project);
        document.setUploadedBy(uploader);
        document.setFileName("design.pdf");
        document.setFilePath(path.toString());
        document.setFileType("application/pdf");
        document.setFileSize(3L);
        return document;
    }

    private User user(Long id, String roleName) {
        User user = new User();
        user.setId(id);
        user.setEmail(roleName.toLowerCase() + "@example.com");
        Role role = org.mockito.Mockito.mock(Role.class);
        org.mockito.Mockito.when(role.getName()).thenReturn(roleName);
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
