package com.manasvi.project_management_backend.controller;

import com.manasvi.project_management_backend.dto.UserCreateRequest;
import com.manasvi.project_management_backend.dto.UserResponse;
import com.manasvi.project_management_backend.dto.UserStatusUpdateRequest;
import com.manasvi.project_management_backend.dto.UserUpdateRequest;
import com.manasvi.project_management_backend.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public List<UserResponse> findAll(@AuthenticationPrincipal UserDetails principal) {
        return userService.findAll(principal.getUsername());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public UserResponse findById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return userService.findById(id, principal.getUsername());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public UserResponse create(
            @Valid @RequestBody UserCreateRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return userService.create(request, principal.getUsername());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public UserResponse update(
            @PathVariable Long id,
            @Valid @RequestBody UserUpdateRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return userService.update(id, request, principal.getUsername());
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public UserResponse updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UserStatusUpdateRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return userService.updateStatus(id, request.active(), principal.getUsername());
    }

    @PatchMapping("/{id}/deactivate")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public UserResponse deactivate(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return userService.deactivate(id, principal.getUsername());
    }
}
