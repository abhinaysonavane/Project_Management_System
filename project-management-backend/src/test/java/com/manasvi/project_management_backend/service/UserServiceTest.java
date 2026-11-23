package com.manasvi.project_management_backend.service;

import com.manasvi.project_management_backend.dto.UserCreateRequest;
import com.manasvi.project_management_backend.dto.UserResponse;
import com.manasvi.project_management_backend.entity.Role;
import com.manasvi.project_management_backend.entity.User;
import com.manasvi.project_management_backend.exception.ForbiddenException;
import com.manasvi.project_management_backend.mapper.UserMapper;
import com.manasvi.project_management_backend.repository.DepartmentRepository;
import com.manasvi.project_management_backend.repository.RoleRepository;
import com.manasvi.project_management_backend.repository.UserRepository;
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
