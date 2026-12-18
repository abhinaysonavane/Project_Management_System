package com.manasvi.project_management_backend.controller;

import com.manasvi.project_management_backend.dto.DailyWorkUpdateRequest;
import com.manasvi.project_management_backend.dto.DailyWorkUpdateResponse;
import com.manasvi.project_management_backend.service.DailyWorkUpdateService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/daily-updates")
public class DailyWorkUpdateController {
    private final DailyWorkUpdateService dailyWorkUpdateService;

    public DailyWorkUpdateController(DailyWorkUpdateService dailyWorkUpdateService) {
        this.dailyWorkUpdateService = dailyWorkUpdateService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('EMPLOYEE')")
    public DailyWorkUpdateResponse create(
            @Valid @RequestBody DailyWorkUpdateRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return dailyWorkUpdateService.create(request, principal.getUsername());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PROJECT_MANAGER', 'EMPLOYEE')")
    public List<DailyWorkUpdateResponse> find(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Long taskId,
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return dailyWorkUpdateService.find(userId, taskId, projectId, fromDate, toDate, principal.getUsername());
    }
}
