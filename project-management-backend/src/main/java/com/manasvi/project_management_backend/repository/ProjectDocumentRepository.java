package com.manasvi.project_management_backend.repository;

import com.manasvi.project_management_backend.entity.ProjectDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectDocumentRepository extends JpaRepository<ProjectDocument, Long> {
    List<ProjectDocument> findByProject_IdOrderByCreatedAtDesc(Long projectId);

    Optional<ProjectDocument> findByIdAndProject_Id(Long id, Long projectId);
}
