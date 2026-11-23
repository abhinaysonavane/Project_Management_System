package com.manasvi.project_management_backend.repository;

import com.manasvi.project_management_backend.entity.TaskStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskStatusHistoryRepository extends JpaRepository<TaskStatusHistory, Long> {
}
