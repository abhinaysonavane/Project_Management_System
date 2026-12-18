package com.manasvi.project_management_backend.service;

import com.manasvi.project_management_backend.dto.UserCreateRequest;
import com.manasvi.project_management_backend.dto.UserResponse;
import com.manasvi.project_management_backend.dto.UserUpdateRequest;
import com.manasvi.project_management_backend.entity.Department;
import com.manasvi.project_management_backend.entity.Role;
import com.manasvi.project_management_backend.entity.User;
import com.manasvi.project_management_backend.exception.BadRequestException;
import com.manasvi.project_management_backend.exception.ForbiddenException;
import com.manasvi.project_management_backend.exception.ResourceNotFoundException;
import com.manasvi.project_management_backend.mapper.UserMapper;
import com.manasvi.project_management_backend.repository.DepartmentRepository;
import com.manasvi.project_management_backend.repository.RoleRepository;
import com.manasvi.project_management_backend.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class UserService {
    private static final Set<String> ADMIN_MANAGED_ROLES = Set.of("PROJECT_MANAGER", "EMPLOYEE");
    private static final Set<String> SUPER_ADMIN_STATUS_ROLES =
            Set.of("ADMIN", "PROJECT_MANAGER", "EMPLOYEE");
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final ActivityLogService activityLogService;

    public UserService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            DepartmentRepository departmentRepository,
            PasswordEncoder passwordEncoder,
            UserMapper userMapper,
            ActivityLogService activityLogService
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.departmentRepository = departmentRepository;
        this.passwordEncoder = passwordEncoder;
        this.userMapper = userMapper;
        this.activityLogService = activityLogService;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> findAll(String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        List<User> users = switch (actor.getRole().getName()) {
            case "SUPER_ADMIN" -> userRepository.findAll();
            case "ADMIN" -> userRepository.findByRole_NameIn(ADMIN_MANAGED_ROLES);
            default -> throw new ForbiddenException("You cannot view user accounts");
        };
        return users.stream().map(userMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse findById(Long id, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        User target = getUserById(id);
        ensureTargetVisible(actor, target);
        return userMapper.toResponse(target);
    }

    @Transactional
    public UserResponse create(UserCreateRequest request, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        validateAllowedRole(actor, request.roleName());
        if (userRepository.existsByEmailIgnoreCase(request.email().trim())) {
            throw new BadRequestException("An account with that email already exists");
        }

        User user = new User();
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setEmail(request.email().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setEmployeeCode(normalizeOptional(request.employeeCode()));
        user.setPhone(normalizeOptional(request.phone()));
        user.setRole(getRole(request.roleName()));
        user.setDepartment(request.departmentId() == null ? null : getDepartment(request.departmentId()));
        user.setActive(true);

        User saved = userRepository.save(user);
        activityLogService.log(actor, "USER", saved.getId(), "USER_CREATED", "Created account with role " + saved.getRole().getName());
        return userMapper.toResponse(saved);
    }

    @Transactional
    public UserResponse update(Long id, UserUpdateRequest request, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        User target = getUserById(id);
        boolean hasProfileChanges = request.firstName() != null
                || request.lastName() != null
                || request.email() != null
                || request.password() != null
                || request.employeeCode() != null
                || request.phone() != null
                || request.departmentId() != null
                || request.roleName() != null;
        if (hasProfileChanges || request.active() == null) {
            ensureTargetManageable(actor, target);
        }

        if (request.email() != null) {
            String email = requireNotBlank(request.email(), "Email").toLowerCase();
            userRepository.findByEmail(email)
                    .filter(existing -> !existing.getId().equals(id))
                    .ifPresent(existing -> {
                        throw new BadRequestException("An account with that email already exists");
                    });
            target.setEmail(email);
        }
        if (request.firstName() != null) {
            target.setFirstName(requireNotBlank(request.firstName(), "First name"));
        }
        if (request.lastName() != null) {
            target.setLastName(requireNotBlank(request.lastName(), "Last name"));
        }
        if (request.password() != null && !request.password().isBlank()) {
            target.setPasswordHash(passwordEncoder.encode(request.password()));
        }
        if (request.employeeCode() != null) {
            target.setEmployeeCode(normalizeOptional(request.employeeCode()));
        }
        if (request.phone() != null) {
            target.setPhone(normalizeOptional(request.phone()));
        }
        if (request.departmentId() != null) {
            target.setDepartment(getDepartment(request.departmentId()));
        }

        String previousRole = target.getRole().getName();
        if (request.roleName() != null) {
            validateAllowedRole(actor, request.roleName());
            target.setRole(getRole(request.roleName()));
        }
        boolean previousActive = target.isActive();
        if (request.active() != null) {
            ensureStatusToggleAllowed(actor, target, request.active());
            target.setActive(request.active());
        }

        User saved = userRepository.save(target);
        if (!previousRole.equals(saved.getRole().getName())) {
            activityLogService.log(actor, "USER", saved.getId(), "USER_ROLE_UPDATED",
                    previousRole + " -> " + saved.getRole().getName());
        }
        logStatusChange(actor, saved, previousActive);
        return userMapper.toResponse(saved);
    }

    @Transactional
    public UserResponse deactivate(Long id, String actorEmail) {
        return updateStatus(id, false, actorEmail);
    }

    @Transactional
    public UserResponse updateStatus(Long id, boolean active, String actorEmail) {
        User actor = getUserByEmail(actorEmail);
        User target = getUserById(id);
        ensureStatusToggleAllowed(actor, target, active);
        boolean previousActive = target.isActive();
        if (previousActive == active) {
            return userMapper.toResponse(target);
        }
        target.setActive(active);
        User saved = userRepository.save(target);
        logStatusChange(actor, saved, previousActive);
        return userMapper.toResponse(saved);
    }

    private void ensureStatusToggleAllowed(User actor, User target, boolean active) {
        if (!active && actor.getId().equals(target.getId())) {
            throw new BadRequestException("You cannot deactivate your own account");
        }
        String actorRole = actor.getRole().getName();
        String targetRole = target.getRole().getName();
        boolean allowed = switch (actorRole) {
            case "SUPER_ADMIN" -> SUPER_ADMIN_STATUS_ROLES.contains(targetRole);
            case "ADMIN" -> ADMIN_MANAGED_ROLES.contains(targetRole);
            default -> false;
        };
        if (!allowed) {
            throw new AccessDeniedException("You cannot change this user's active status");
        }
    }

    private void logStatusChange(User actor, User target, boolean previousActive) {
        if (previousActive != target.isActive()) {
            String action = target.isActive() ? "USER_ACTIVATED" : "USER_DEACTIVATED";
            activityLogService.log(actor, "USER", target.getId(), action, target.getEmail());
        }
    }

    private void ensureTargetManageable(User actor, User target) {
        String actorRole = actor.getRole().getName();
        String targetRole = target.getRole().getName();
        if (actorRole.equals("SUPER_ADMIN") && targetRole.equals("ADMIN")) {
            return;
        }
        if (actorRole.equals("ADMIN") && ADMIN_MANAGED_ROLES.contains(targetRole)) {
            return;
        }
        throw new ForbiddenException("You cannot manage this user account");
    }

    private void ensureTargetVisible(User actor, User target) {
        String actorRole = actor.getRole().getName();
        if (actorRole.equals("SUPER_ADMIN")) {
            return;
        }
        if (actorRole.equals("ADMIN") && ADMIN_MANAGED_ROLES.contains(target.getRole().getName())) {
            return;
        }
        throw new ForbiddenException("You cannot view this user account");
    }

    private void validateAllowedRole(User actor, String roleName) {
        String normalized = roleName.trim().toUpperCase();
        boolean allowed = switch (actor.getRole().getName()) {
            case "SUPER_ADMIN" -> normalized.equals("ADMIN");
            case "ADMIN" -> ADMIN_MANAGED_ROLES.contains(normalized);
            default -> false;
        };
        if (!allowed) {
            throw new ForbiddenException("You cannot assign the requested role");
        }
    }

    private User getUserById(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private Role getRole(String name) {
        return roleRepository.findByRoleName(name.trim().toUpperCase())
                .orElseThrow(() -> new BadRequestException("Unknown role"));
    }

    private Department getDepartment(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
    }

    private String requireNotBlank(String value, String field) {
        String normalized = value.trim();
        if (normalized.isEmpty()) {
            throw new BadRequestException(field + " cannot be blank");
        }
        return normalized;
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }
}
