package com.manasvi.project_management_backend.service;

import com.manasvi.project_management_backend.entity.ActivityLog;
import com.manasvi.project_management_backend.entity.User;
import com.manasvi.project_management_backend.repository.ActivityLogRepository;
import org.springframework.stereotype.Service;

@Service
public class ActivityLogService {
    private final ActivityLogRepository activityLogRepository;

    public ActivityLogService(ActivityLogRepository activityLogRepository) {
        this.activityLogRepository = activityLogRepository;
    }

    public void log(User actor, String entityType, Long entityId, String action, String details) {
        ActivityLog activityLog = new ActivityLog();
        activityLog.setUser(actor);
        activityLog.setEntityType(entityType);
        activityLog.setEntityId(entityId);
        activityLog.setAction(action);
        activityLog.setDetails(details);
        activityLogRepository.save(activityLog);
    }
}
