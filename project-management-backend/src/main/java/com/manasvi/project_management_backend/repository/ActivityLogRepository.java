package com.manasvi.project_management_backend.repository;

import com.manasvi.project_management_backend.entity.ActivityLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {
}
