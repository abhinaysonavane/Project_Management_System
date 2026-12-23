package com.manasvi.project_management_backend.service;

import com.manasvi.project_management_backend.dto.TaskAttachmentResponse;
import com.manasvi.project_management_backend.entity.Task;
import com.manasvi.project_management_backend.entity.TaskAttachment;
import com.manasvi.project_management_backend.entity.User;
import com.manasvi.project_management_backend.exception.BadRequestException;
import com.manasvi.project_management_backend.exception.ForbiddenException;
import com.manasvi.project_management_backend.exception.ResourceNotFoundException;
import com.manasvi.project_management_backend.repository.TaskAssigneeRepository;
import com.manasvi.project_management_backend.repository.TaskAttachmentRepository;
import com.manasvi.project_management_backend.repository.TaskRepository;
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
import java.util.Map;
import java.util.UUID;

@Service
public class TaskAttachmentService {
    private static final long MAX_FILE_SIZE_BYTES = 10 * 1024 * 1024;
    public static final String DOCX_CONTENT_TYPE =
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
    private static final Map<String, String> ALLOWED_CONTENT_TYPES = Map.of(
            ".pdf", "application/pdf",
            ".jpg", "image/jpeg",
            ".jpeg", "image/jpeg",
            ".png", "image/png",
            ".docx", DOCX_CONTENT_TYPE
    );

    private final TaskAttachmentRepository attachmentRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final TaskAssigneeRepository taskAssigneeRepository;
    private final Path tasksUploadDirectory;

    public TaskAttachmentService(
            TaskAttachmentRepository attachmentRepository,
            TaskRepository taskRepository,
            UserRepository userRepository,
            TaskAssigneeRepository taskAssigneeRepository,
            @Value("${app.uploads.tasks-dir:uploads/tasks}") String tasksUploadDirectory
    ) {
        this.attachmentRepository = attachmentRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.taskAssigneeRepository = taskAssigneeRepository;
        this.tasksUploadDirectory = Path.of(tasksUploadDirectory).toAbsolutePath().normalize();
    }

    @Transactional
    public TaskAttachmentResponse upload(Long taskId, MultipartFile file, String actorEmail) throws IOException {
        User actor = getUserByEmail(actorEmail);
        if (!"EMPLOYEE".equals(actor.getRole().getName())) {
            throw new ForbiddenException("Only employees can upload task attachments");
        }

        Task task = getTask(taskId);
        ensureEmployeeAssigned(actor, task);
        String contentType = validateFile(file);

        String originalFileName = file.getOriginalFilename().replace('\\', '/');
        originalFileName = originalFileName.substring(originalFileName.lastIndexOf('/') + 1);
        String extension = originalFileName.substring(originalFileName.lastIndexOf('.')).toLowerCase(Locale.ROOT);
        String storedFileName = UUID.randomUUID() + extension;
        Path taskDirectory = tasksUploadDirectory.resolve(taskId.toString()).normalize();
        if (!taskDirectory.startsWith(tasksUploadDirectory)) {
            throw new BadRequestException("Invalid task attachment location");
        }
        Files.createDirectories(taskDirectory);
        Path destination = taskDirectory.resolve(storedFileName);
        try (var inputStream = file.getInputStream()) {
            Files.copy(inputStream, destination);
        }

        TaskAttachment attachment = new TaskAttachment();
        attachment.setTask(task);
        attachment.setUploadedBy(actor);
        attachment.setOriginalFileName(originalFileName);
        attachment.setStoredFileName(storedFileName);
        attachment.setFilePath(destination.toString());
        attachment.setContentType(contentType);
        attachment.setFileSize(file.getSize());
        try {
            return toResponse(attachmentRepository.save(attachment));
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
    public List<TaskAttachmentResponse> findByTask(Long taskId, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        Task task = getTask(taskId);
        ensureCanAccess(actor, task);
        return attachmentRepository.findByTask_IdOrderByUploadedAtDesc(taskId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public DownloadableAttachment download(Long taskId, Long attachmentId, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        Task task = getTask(taskId);
        ensureCanAccess(actor, task);
        TaskAttachment attachment = attachmentRepository.findByIdAndTask_Id(attachmentId, taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task attachment not found"));
        Path path = Path.of(attachment.getFilePath()).toAbsolutePath().normalize();
        if (!Files.isRegularFile(path)) {
            throw new ResourceNotFoundException("Task attachment file not found");
        }
        return new DownloadableAttachment(
                new FileSystemResource(path),
                attachment.getOriginalFileName(),
                attachment.getContentType()
        );
    }

    public static String validateFile(MultipartFile file) {
        String fileName = file.getOriginalFilename();
        if (file.isEmpty() || file.getSize() > MAX_FILE_SIZE_BYTES
                || fileName == null || fileName.length() > 255) {
            throw new BadRequestException("Only non-empty PDF, JPEG, PNG, and DOCX files are allowed");
        }
        String normalizedFileName = fileName.toLowerCase(Locale.ROOT);
        String baseName = normalizedFileName.substring(
                Math.max(normalizedFileName.lastIndexOf('\\'), normalizedFileName.lastIndexOf('/')) + 1
        );
        int extensionStart = baseName.lastIndexOf('.');
        if (extensionStart < 0) {
            throw new BadRequestException("Only non-empty PDF, JPEG, PNG, and DOCX files are allowed");
        }
        String extension = baseName.substring(extensionStart);
        String expectedContentType = ALLOWED_CONTENT_TYPES.get(extension);
        if (expectedContentType == null
                || !expectedContentType.equalsIgnoreCase(file.getContentType())) {
            throw new BadRequestException("Only non-empty PDF, JPEG, PNG, and DOCX files are allowed");
        }
        return expectedContentType;
    }

    private void ensureCanAccess(User actor, Task task) {
        String role = actor.getRole().getName();
        if (role.equals("SUPER_ADMIN") || role.equals("ADMIN")) {
            return;
        }
        if ((role.equals("PROJECT_MANAGER") || role.equals("MANAGER"))
                && task.getProject().getProjectManager() != null
                && task.getProject().getProjectManager().getId().equals(actor.getId())) {
            return;
        }
        if (role.equals("EMPLOYEE")) {
            ensureEmployeeAssigned(actor, task);
            return;
        }
        throw new ForbiddenException("You cannot access task attachments");
    }

    private void ensureEmployeeAssigned(User actor, Task task) {
        if (!taskAssigneeRepository.existsByTask_IdAndUser_Id(task.getId(), actor.getId())) {
            throw new ForbiddenException("You can only access attachments for tasks assigned to you");
        }
    }

    private TaskAttachmentResponse toResponse(TaskAttachment attachment) {
        User uploader = attachment.getUploadedBy();
        return new TaskAttachmentResponse(
                attachment.getId(),
                attachment.getOriginalFileName(),
                uploader.getFirstName() + " " + uploader.getLastName(),
                attachment.getUploadedAt(),
                attachment.getFileSize()
        );
    }

    private Task getTask(Long id) {
        return taskRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Task not found"));
    }

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    public record DownloadableAttachment(Resource resource, String fileName, String contentType) {
    }
}
