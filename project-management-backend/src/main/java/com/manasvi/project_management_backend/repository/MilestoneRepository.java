package com.manasvi.project_management_backend.repository;

import com.manasvi.project_management_backend.entity.Milestone;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MilestoneRepository extends JpaRepository<Milestone, Long> {
    List<Milestone> findByProject_IdOrderByDueDateAsc(Long projectId);

    Optional<Milestone> findByIdAndProject_Id(Long id, Long projectId);
}
