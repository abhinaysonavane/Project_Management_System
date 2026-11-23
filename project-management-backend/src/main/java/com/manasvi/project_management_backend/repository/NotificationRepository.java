package com.manasvi.project_management_backend.repository;

import com.manasvi.project_management_backend.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
}
