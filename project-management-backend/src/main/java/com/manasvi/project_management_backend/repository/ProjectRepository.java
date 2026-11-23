package com.manasvi.project_management_backend.repository;

import com.manasvi.project_management_backend.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectRepository extends JpaRepository<Project, Long> {
}
