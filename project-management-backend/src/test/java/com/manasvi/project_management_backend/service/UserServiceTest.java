package com.manasvi.project_management_backend.service;

import com.manasvi.project_management_backend.dto.UserCreateRequest;
import com.manasvi.project_management_backend.dto.UserResponse;
import com.manasvi.project_management_backend.dto.UserUpdateRequest;
import com.manasvi.project_management_backend.entity.Role;
import com.manasvi.project_management_backend.entity.User;
import com.manasvi.project_management_backend.exception.BadRequestException;
import com.manasvi.project_management_backend.exception.ForbiddenException;
import com.manasvi.project_management_backend.mapper.UserMapper;
import com.manasvi.project_management_backend.repository.DepartmentRepository;
import com.manasvi.project_management_backend.repository.RoleRepository;
import com.manasvi.project_management_backend.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private UserMapper userMapper;

    @Mock
    private ActivityLogService activityLogService;

    @InjectMocks
    private UserService userService;

    @Test
    void createHashesPasswordBeforeSavingAndReturnsSafeResponse() {
        User actor = userWithRole(1L, "SUPER_ADMIN");
        Role adminRole = role("ADMIN");
        UserResponse response = new UserResponse(
                2L, "ADMIN-001", "Asha", "Admin", "asha@example.com", null,
                true, "ADMIN", null, null, null, null
        );
        when(userRepository.findByEmail("root@example.com")).thenReturn(Optional.of(actor));
        when(userRepository.existsByEmailIgnoreCase("asha@example.com")).thenReturn(false);
        when(roleRepository.findByRoleName("ADMIN")).thenReturn(Optional.of(adminRole));
        when(passwordEncoder.encode("StrongPassword1!")).thenReturn("$2a$encoded");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(userMapper.toResponse(any(User.class))).thenReturn(response);

        UserResponse result = userService.create(
                new UserCreateRequest(
                        "Asha", "Admin", "asha@example.com", "StrongPassword1!",
                        "ADMIN-001", null, null, "ADMIN"
                ),
                "root@example.com"
        );

        ArgumentCaptor<User> savedUser = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(savedUser.capture());
        assertEquals("$2a$encoded", savedUser.getValue().getPasswordHash());
        assertEquals("asha@example.com", result.email());
        assertEquals("ADMIN", result.role());
    }

    @Test
    void superAdminCannotCreateAnEmployeeAccount() {
        User actor = userWithRole(1L, "SUPER_ADMIN");
        when(userRepository.findByEmail("root@example.com"))
                .thenReturn(Optional.of(actor));

        assertThrows(ForbiddenException.class, () -> userService.create(
                new UserCreateRequest(
                        "Eli", "Employee", "eli@example.com", "StrongPassword1!",
                        null, null, null, "EMPLOYEE"
                ),
                "root@example.com"
        ));
    }

    @Test
    void superAdminCanActivateAndDeactivateAllManagedRoles() {
        for (String targetRole : new String[]{"ADMIN", "PROJECT_MANAGER", "EMPLOYEE"}) {
            assertStatusToggle("SUPER_ADMIN", targetRole, true);
            assertStatusToggle("SUPER_ADMIN", targetRole, false);
        }
    }

    @Test
    void adminCanActivateAndDeactivateProjectManagersAndEmployees() {
        for (String targetRole : new String[]{"PROJECT_MANAGER", "EMPLOYEE"}) {
            assertStatusToggle("ADMIN", targetRole, true);
            assertStatusToggle("ADMIN", targetRole, false);
        }
    }

    @Test
    void adminCannotChangeAdminOrSuperAdminStatus() {
        for (String targetRole : new String[]{"ADMIN", "SUPER_ADMIN"}) {
            assertStatusToggleDenied("ADMIN", targetRole);
        }
    }

    @Test
    void superAdminCannotChangeAnotherSuperAdminStatus() {
        assertStatusToggleDenied("SUPER_ADMIN", "SUPER_ADMIN");
    }

    @Test
    void projectManagersAndEmployeesCannotChangeUserStatus() {
        assertStatusToggleDenied("PROJECT_MANAGER", "EMPLOYEE");
        assertStatusToggleDenied("EMPLOYEE", "EMPLOYEE");
    }

    @Test
    void superAdminCanUpdateAllowedTargetStatusThroughUserUpdate() {
        User actor = userWithRole(1L, "SUPER_ADMIN");
        User target = userWithRole(2L, "PROJECT_MANAGER");
        target.setEmail("target@example.com");
        target.setActive(false);
        when(userRepository.findByEmail("root@example.com")).thenReturn(Optional.of(actor));
        when(userRepository.findById(2L)).thenReturn(Optional.of(target));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(userMapper.toResponse(any(User.class))).thenReturn(null);

        userService.update(
                2L,
                new UserUpdateRequest(null, null, null, null, null, null, null, null, true),
                "root@example.com"
        );

        assertEquals(true, target.isActive());
        verify(activityLogService).log(
                actor, "USER", 2L, "USER_ACTIVATED", "target@example.com"
        );
    }

    @Test
    void userCannotDeactivateTheirOwnAccount() {
        User actor = new User();
        actor.setId(1L);
        actor.setEmail("root@example.com");
        when(userRepository.findByEmail("root@example.com")).thenReturn(Optional.of(actor));
        when(userRepository.findById(1L)).thenReturn(Optional.of(actor));

        assertThrows(BadRequestException.class,
                () -> userService.updateStatus(1L, false, "root@example.com"));
    }

    @Test
    void updateHashesNonBlankPasswordBeforeSaving() {
        assertPasswordUpdate("NewPassword1!", "$2a$encoded", true);
    }

    @Test
    void updatePreservesExistingHashForBlankPassword() {
        assertPasswordUpdate("   ", "existing-hash", false);
    }

    private void assertStatusToggle(String actorRole, String targetRole, boolean active) {
        reset(userRepository, userMapper, activityLogService);
        User actor = userWithRole(1L, actorRole);
        User target = userWithRole(2L, targetRole);
        target.setEmail("target@example.com");
        target.setActive(!active);
        String actorEmail = actor.getEmail();
        when(userRepository.findByEmail(actorEmail)).thenReturn(Optional.of(actor));
        when(userRepository.findById(2L)).thenReturn(Optional.of(target));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(userMapper.toResponse(any(User.class))).thenReturn(null);

        userService.updateStatus(2L, active, actorEmail);

        assertEquals(active, target.isActive());
        verify(userRepository).save(target);
        verify(activityLogService).log(
                actor, "USER", 2L, active ? "USER_ACTIVATED" : "USER_DEACTIVATED", "target@example.com"
        );
    }

    private void assertStatusToggleDenied(String actorRole, String targetRole) {
        reset(userRepository, userMapper, activityLogService);
        User actor = userWithRole(1L, actorRole);
        User target = userWithRole(2L, targetRole);
        String actorEmail = actor.getEmail();
        when(userRepository.findByEmail(actorEmail)).thenReturn(Optional.of(actor));
        when(userRepository.findById(2L)).thenReturn(Optional.of(target));

        assertThrows(AccessDeniedException.class,
                () -> userService.updateStatus(2L, false, actorEmail));
        verify(userRepository, never()).save(any(User.class));
    }

    private void assertPasswordUpdate(String password, String encodedPassword, boolean encode) {
        reset(userRepository, passwordEncoder, userMapper);
        User actor = userWithRole(1L, "SUPER_ADMIN");
        User target = userWithRole(2L, "ADMIN");
        target.setPasswordHash("existing-hash");
        when(userRepository.findByEmail("root@example.com")).thenReturn(Optional.of(actor));
        when(userRepository.findById(2L)).thenReturn(Optional.of(target));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(userMapper.toResponse(any(User.class))).thenReturn(null);
        if (encode) {
            when(passwordEncoder.encode(password)).thenReturn(encodedPassword);
        }

        userService.update(
                2L,
                new UserUpdateRequest(null, null, null, password, null, null, null, null, null),
                "root@example.com"
        );

        assertEquals(encodedPassword, target.getPasswordHash());
        if (encode) {
            verify(passwordEncoder).encode(password);
        } else {
            verify(passwordEncoder, never()).encode(any());
        }
        verify(userRepository).save(target);
    }

    private User userWithRole(Long id, String roleName) {
        User user = new User();
        user.setId(id);
        user.setEmail(roleName.equals("SUPER_ADMIN") ? "root@example.com" : "user@example.com");
        user.setRole(role(roleName));
        return user;
    }

    private Role role(String name) {
        Role role = org.mockito.Mockito.mock(Role.class);
        when(role.getName()).thenReturn(name);
        return role;
    }
}
