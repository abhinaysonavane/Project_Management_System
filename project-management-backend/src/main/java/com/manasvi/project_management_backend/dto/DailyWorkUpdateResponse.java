package com.manasvi.project_management_backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record DailyWorkUpdateResponse(
        Long id,
        Long taskId,
        String taskTitle,
        Long projectId,
        String projectName,
        Long userId,
        String userName,
        String userRole,
        LocalDate workDate,
        BigDecimal hoursWorked,
        String description,
        Byte progressPercent,
        LocalDateTime createdAt
) {
}
