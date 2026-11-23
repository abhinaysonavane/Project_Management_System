package com.manasvi.project_management_backend.repository;

import com.manasvi.project_management_backend.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {
    @Query("select role from Role role where role.name = :roleName")
    Optional<Role> findByRoleName(@Param("roleName") String roleName);
}
