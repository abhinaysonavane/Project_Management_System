package com.manasvi.project_management_backend.controller;

import com.manasvi.project_management_backend.service.ActivityLogService;
import com.manasvi.project_management_backend.service.CommentService;
import com.manasvi.project_management_backend.service.TaskAttachmentService;
import com.manasvi.project_management_backend.service.TaskService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class ControllerAuthorizationTest {
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void activityAndStatusHistoryControllersRejectUnsupportedRoles() {
        try (AnnotationConfigApplicationContext context =
                     new AnnotationConfigApplicationContext(SecurityTestConfiguration.class)) {
            authenticateAs("ROLE_AUDITOR");
            ActivityLogController activityController = context.getBean(ActivityLogController.class);
            TaskController taskController = context.getBean(TaskController.class);
            UserDetails principal = User.withUsername("auditor@example.com").password("").roles("AUDITOR").build();

            assertThrows(AccessDeniedException.class,
                    () -> activityController.findAll(null, null, null, principal));
            assertThrows(AccessDeniedException.class,
                    () -> taskController.findStatusHistory(11L, principal));
        }
    }

    @Test
    void employeeRoleIsAllowedThroughReadOnlyControllerGuards() {
        try (AnnotationConfigApplicationContext context =
                     new AnnotationConfigApplicationContext(SecurityTestConfiguration.class)) {
            authenticateAs("ROLE_EMPLOYEE");
            ActivityLogController activityController = context.getBean(ActivityLogController.class);
            TaskController taskController = context.getBean(TaskController.class);
            UserDetails principal = User.withUsername("employee@example.com").password("").roles("EMPLOYEE").build();

            activityController.findAll(null, null, null, principal);
            taskController.findStatusHistory(11L, principal);

            verify(context.getBean(ActivityLogService.class))
                    .findAll(null, null, null, "employee@example.com");
            verify(context.getBean(TaskService.class))
                    .findStatusHistory(11L, "employee@example.com");
        }
    }

    private void authenticateAs(String role) {
        SecurityContext securityContext = SecurityContextHolder.createEmptyContext();
        securityContext.setAuthentication(new UsernamePasswordAuthenticationToken(
                "test@example.com",
                "",
                List.of(new SimpleGrantedAuthority(role))
        ));
        SecurityContextHolder.setContext(securityContext);
    }

    @Configuration
    @EnableMethodSecurity
    static class SecurityTestConfiguration {
        @Bean
        ActivityLogService activityLogService() {
            return mock(ActivityLogService.class);
        }

        @Bean
        TaskService taskService() {
            return mock(TaskService.class);
        }

        @Bean
        TaskAttachmentService taskAttachmentService() {
            return mock(TaskAttachmentService.class);
        }

        @Bean
        CommentService commentService() {
            return mock(CommentService.class);
        }

        @Bean
        ActivityLogController activityLogController(ActivityLogService service) {
            return new ActivityLogController(service);
        }

        @Bean
        TaskController taskController(
                TaskService taskService,
                TaskAttachmentService attachmentService,
                CommentService commentService
        ) {
            return new TaskController(taskService, attachmentService, commentService);
        }
    }
}
