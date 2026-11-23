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
@Table(name = "task_assignees")
public class TaskAssignee {
    @EmbeddedId
    private TaskAssigneeId id;

    @MapsId("taskId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "task_id", nullable = false)
    private Task task;

    @MapsId("userId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @CreationTimestamp
    @Column(name = "assigned_at", nullable = false, columnDefinition = "TIMESTAMP")
    private LocalDateTime assignedAt;

    protected TaskAssignee() {
    }

    public TaskAssigneeId getId() {
        return id;
    }

    public void setId(TaskAssigneeId id) {
        this.id = id;
    }

    public Task getTask() {
        return task;
    }

    public void setTask(Task task) {
        this.task = task;
        Long userId = this.id == null ? null : this.id.getUserId();
        this.id = new TaskAssigneeId(task == null ? null : task.getId(), userId);
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
        Long taskId = this.id == null ? null : this.id.getTaskId();
        this.id = new TaskAssigneeId(taskId, user == null ? null : user.getId());
    }

    public LocalDateTime getAssignedAt() {
        return assignedAt;
    }
}
