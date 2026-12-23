package com.manasvi.project_management_backend.repository;

import com.manasvi.project_management_backend.entity.TaskStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskStatusHistoryRepository extends JpaRepository<TaskStatusHistory, Long> {
    List<TaskStatusHistory> findByTask_IdOrderByCreatedAtAsc(Long taskId);
}
