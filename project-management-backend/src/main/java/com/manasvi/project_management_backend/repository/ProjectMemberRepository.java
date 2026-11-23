package com.manasvi.project_management_backend.repository;

import com.manasvi.project_management_backend.entity.ProjectMember;
import com.manasvi.project_management_backend.entity.ProjectMemberId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProjectMemberRepository extends JpaRepository<ProjectMember, ProjectMemberId> {
    List<ProjectMember> findByProject_Id(Long projectId);

    List<ProjectMember> findByUser_Id(Long userId);

    boolean existsByProject_IdAndUser_Id(Long projectId, Long userId);

    void deleteByProject_IdAndUser_Id(Long projectId, Long userId);
}
