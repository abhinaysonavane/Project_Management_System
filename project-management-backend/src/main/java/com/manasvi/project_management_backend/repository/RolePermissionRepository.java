package com.manasvi.project_management_backend.repository;

import com.manasvi.project_management_backend.entity.RolePermission;
import com.manasvi.project_management_backend.entity.RolePermissionId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RolePermissionRepository extends JpaRepository<RolePermission, RolePermissionId> {
}
