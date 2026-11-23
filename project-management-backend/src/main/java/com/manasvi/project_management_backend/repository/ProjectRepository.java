package com.manasvi.project_management_backend.repository;

import com.manasvi.project_management_backend.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Long> {
    List<Project> findByProjectManager_Id(Long projectManagerId);

    @Query("""
            select project
            from Project project
            where exists (
                select member.id.projectId
                from ProjectMember member
                where member.project.id = project.id and member.user.id = :userId
            )
            """)
    List<Project> findAllForMember(@Param("userId") Long userId);
}
