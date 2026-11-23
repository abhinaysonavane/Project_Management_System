package com.manasvi.project_management_backend.repository;

import com.manasvi.project_management_backend.entity.TaskAssignee;
import com.manasvi.project_management_backend.entity.TaskAssigneeId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskAssigneeRepository extends JpaRepository<TaskAssignee, TaskAssigneeId> {
    List<TaskAssignee> findByTask_Id(Long taskId);

    List<TaskAssignee> findByUser_Id(Long userId);

    boolean existsByTask_IdAndUser_Id(Long taskId, Long userId);

    void deleteByTask_IdAndUser_Id(Long taskId, Long userId);
}
