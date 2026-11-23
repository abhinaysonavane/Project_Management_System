package com.manasvi.project_management_backend.repository;

import com.manasvi.project_management_backend.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskRepository extends JpaRepository<Task, Long> {
}
