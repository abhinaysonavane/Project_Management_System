package com.manasvi.project_management_backend.mapper;

import com.manasvi.project_management_backend.dto.NotificationResponse;
import com.manasvi.project_management_backend.entity.Notification;
import org.springframework.stereotype.Component;

@Component
public class NotificationMapper {
    public NotificationResponse toResponse(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getType(),
                notification.getReadAt(),
                notification.getCreatedAt()
        );
    }
}
