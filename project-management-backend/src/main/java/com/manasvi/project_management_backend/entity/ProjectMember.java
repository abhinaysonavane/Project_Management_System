package com.manasvi.project_management_backend.entity;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "project_members")
public class ProjectMember {
    @EmbeddedId
    private ProjectMemberId id;

    @MapsId("projectId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @MapsId("userId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @CreationTimestamp
    @Column(name = "joined_at", nullable = false, columnDefinition = "TIMESTAMP")
    private LocalDateTime joinedAt;

    protected ProjectMember() {
    }

    public ProjectMemberId getId() {
        return id;
    }

    public void setId(ProjectMemberId id) {
        this.id = id;
    }

    public Project getProject() {
        return project;
    }

    public void setProject(Project project) {
        this.project = project;
        Long userId = this.id == null ? null : this.id.getUserId();
        this.id = new ProjectMemberId(project == null ? null : project.getId(), userId);
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
        Long projectId = this.id == null ? null : this.id.getProjectId();
        this.id = new ProjectMemberId(projectId, user == null ? null : user.getId());
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }
}
