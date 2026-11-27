package com.manasvi.project_management_backend.repository;

import com.manasvi.project_management_backend.entity.TaskAttachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TaskAttachmentRepository extends JpaRepository<TaskAttachment, Long> {
    List<TaskAttachment> findByTask_IdOrderByUploadedAtDesc(Long taskId);

    Optional<TaskAttachment> findByIdAndTask_Id(Long id, Long taskId);
}
