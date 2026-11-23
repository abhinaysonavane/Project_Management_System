package com.manasvi.project_management_backend.repository;

import com.manasvi.project_management_backend.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {
    List<Task> findByProject_IdIn(Collection<Long> projectIds);

    List<Task> findByProject_Id(Long projectId);
}
