package com.manasvi.project_management_backend.service;

import com.manasvi.project_management_backend.dto.ProjectDocumentResponse;
import com.manasvi.project_management_backend.entity.Project;
import com.manasvi.project_management_backend.entity.ProjectDocument;
import com.manasvi.project_management_backend.entity.User;
import com.manasvi.project_management_backend.exception.BadRequestException;
import com.manasvi.project_management_backend.exception.ForbiddenException;
import com.manasvi.project_management_backend.exception.ResourceNotFoundException;
import com.manasvi.project_management_backend.repository.ProjectDocumentRepository;
import com.manasvi.project_management_backend.repository.ProjectMemberRepository;
import com.manasvi.project_management_backend.repository.ProjectRepository;
import com.manasvi.project_management_backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class ProjectDocumentService {
    private final ProjectDocumentRepository documentRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final ActivityLogService activityLogService;
    private final Path projectUploadsDirectory;

    public ProjectDocumentService(
            ProjectDocumentRepository documentRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            UserRepository userRepository,
            ActivityLogService activityLogService,
            @Value("${app.uploads.projects-dir:uploads/projects}") String projectUploadsDirectory
    ) {
        this.documentRepository = documentRepository;
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.userRepository = userRepository;
        this.activityLogService = activityLogService;
        this.projectUploadsDirectory = Path.of(projectUploadsDirectory).toAbsolutePath().normalize();
    }

    @Transactional
    public ProjectDocumentResponse upload(Long projectId, MultipartFile file, String actorEmail) throws IOException {
        User actor = getUserByEmail(actorEmail);
        Project project = getProject(projectId);
        ensureCanWrite(actor, project);
        String contentType = TaskAttachmentService.validateFile(file);

        String originalFileName = file.getOriginalFilename().replace('\\', '/');
        originalFileName = originalFileName.substring(originalFileName.lastIndexOf('/') + 1);
        String extension = originalFileName.substring(originalFileName.lastIndexOf('.')).toLowerCase(Locale.ROOT);
        String storedFileName = UUID.randomUUID() + extension;
        Path projectDirectory = projectUploadsDirectory.resolve(projectId.toString()).normalize();
        if (!projectDirectory.startsWith(projectUploadsDirectory)) {
            throw new BadRequestException("Invalid project document location");
        }
        Files.createDirectories(projectDirectory);
        Path destination = projectDirectory.resolve(storedFileName).normalize();
        if (!destination.startsWith(projectDirectory) || destination.toString().length() > 500) {
            throw new BadRequestException("Project document path is invalid");
        }
        try (var inputStream = file.getInputStream()) {
            Files.copy(inputStream, destination);
        }

        ProjectDocument document = new ProjectDocument();
        document.setProject(project);
        document.setTask(null);
        document.setUploadedBy(actor);
        document.setFileName(originalFileName);
        document.setFilePath(destination.toString());
        document.setFileType(contentType);
        document.setFileSize(file.getSize());
        try {
            ProjectDocument saved = documentRepository.save(document);
            activityLogService.log(actor, "PROJECT", projectId, "PROJECT_DOCUMENT_UPLOADED", originalFileName);
            return toResponse(saved);
        } catch (RuntimeException exception) {
            try {
                Files.deleteIfExists(destination);
            } catch (IOException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public List<ProjectDocumentResponse> findAll(Long projectId, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        Project project = getProject(projectId);
        ensureCanRead(actor, project);
        return documentRepository.findByProject_IdOrderByCreatedAtDesc(projectId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public DownloadableDocument download(Long projectId, Long documentId, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        Project project = getProject(projectId);
        ensureCanRead(actor, project);
        ProjectDocument document = getDocument(projectId, documentId);
        Path path = resolveManagedPath(document.getFilePath());
        if (!Files.isRegularFile(path)) {
            throw new ResourceNotFoundException("Project document file not found");
        }
        return new DownloadableDocument(
                new FileSystemResource(path),
                document.getFileName(),
                document.getFileType() == null ? "application/octet-stream" : document.getFileType()
        );
    }

    @Transactional
    public void delete(Long projectId, Long documentId, String actorEmail) throws IOException {
        User actor = getUserByEmail(actorEmail);
        Project project = getProject(projectId);
        ensureCanWrite(actor, project);
        ProjectDocument document = getDocument(projectId, documentId);
        Files.deleteIfExists(resolveManagedPath(document.getFilePath()));
        documentRepository.delete(document);
        activityLogService.log(actor, "PROJECT", projectId, "PROJECT_DOCUMENT_DELETED", document.getFileName());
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
        throw new ForbiddenException("You cannot access documents for this project");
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
        throw new ForbiddenException("You cannot manage documents for this project");
    }

    private ProjectDocumentResponse toResponse(ProjectDocument document) {
        User uploader = document.getUploadedBy();
        return new ProjectDocumentResponse(
                document.getId(),
                document.getProject().getId(),
                document.getFileName(),
                document.getFileType(),
                document.getFileSize(),
                uploader.getFirstName() + " " + uploader.getLastName(),
                document.getCreatedAt()
        );
    }

    private Path resolveManagedPath(String filePath) {
        Path path = Path.of(filePath).toAbsolutePath().normalize();
        if (!path.startsWith(projectUploadsDirectory)) {
            throw new BadRequestException("Project document path is invalid");
        }
        return path;
    }

    private ProjectDocument getDocument(Long projectId, Long documentId) {
        return documentRepository.findByIdAndProject_Id(documentId, projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project document not found"));
    }

    private Project getProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
    }

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    public record DownloadableDocument(Resource resource, String fileName, String contentType) {
    }
}
