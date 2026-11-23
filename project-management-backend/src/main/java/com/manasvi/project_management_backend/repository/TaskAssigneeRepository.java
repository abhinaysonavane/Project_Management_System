package com.manasvi.project_management_backend.repository;

import com.manasvi.project_management_backend.entity.TaskAssignee;
import com.manasvi.project_management_backend.entity.TaskAssigneeId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskAssigneeRepository extends JpaRepository<TaskAssignee, TaskAssigneeId> {
}
