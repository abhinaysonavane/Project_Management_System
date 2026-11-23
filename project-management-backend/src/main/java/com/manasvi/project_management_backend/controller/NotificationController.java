package com.manasvi.project_management_backend.controller;

import com.manasvi.project_management_backend.dto.NotificationResponse;
import com.manasvi.project_management_backend.service.NotificationService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public List<NotificationResponse> findAll(@AuthenticationPrincipal UserDetails principal) {
        return notificationService.listForUser(principal.getUsername());
    }

    @PatchMapping("/{id}/read")
    @PreAuthorize("isAuthenticated()")
    public NotificationResponse markRead(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return notificationService.markRead(id, principal.getUsername());
    }
}
