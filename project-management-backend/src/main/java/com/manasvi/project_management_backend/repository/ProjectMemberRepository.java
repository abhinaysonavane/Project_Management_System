package com.manasvi.project_management_backend.repository;

import com.manasvi.project_management_backend.entity.ProjectMember;
import com.manasvi.project_management_backend.entity.ProjectMemberId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectMemberRepository extends JpaRepository<ProjectMember, ProjectMemberId> {
}
