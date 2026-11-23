package com.manasvi.project_management_backend.dto;

public record DashboardSummaryResponse(
        long totalProjects,
        long ongoingProjects,
        long completedProjects,
        long pendingTasks,
        long inProgressTasks,
        long underReviewTasks,
        long overdueTasks
) {
}
