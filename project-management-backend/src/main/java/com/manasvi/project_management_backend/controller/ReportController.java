package com.manasvi.project_management_backend.controller;

import com.manasvi.project_management_backend.dto.DashboardSummaryResponse;
import com.manasvi.project_management_backend.service.ReportService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROJECT_MANAGER', 'EMPLOYEE')")
    public DashboardSummaryResponse getSummary(@AuthenticationPrincipal UserDetails principal) {
        return reportService.getSummary(principal.getUsername());
    }
}
