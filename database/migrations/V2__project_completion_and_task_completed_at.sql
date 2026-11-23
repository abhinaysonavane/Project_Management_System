USE project_management_db;

ALTER TABLE projects
    ADD COLUMN completion_percentage TINYINT UNSIGNED NOT NULL DEFAULT 0 AFTER priority,
    ADD CONSTRAINT chk_projects_completion_percentage CHECK (completion_percentage <= 100);

ALTER TABLE tasks
    ADD COLUMN completed_at TIMESTAMP NULL AFTER due_date;

UPDATE tasks t
LEFT JOIN (
    SELECT task_id, MAX(created_at) AS completed_at
    FROM task_status_history
    WHERE to_status = 'COMPLETED'
    GROUP BY task_id
) h ON h.task_id = t.id
SET t.completed_at = COALESCE(h.completed_at, t.updated_at)
WHERE t.status = 'COMPLETED';

UPDATE projects p
SET p.completion_percentage = COALESCE(
    (
        SELECT ROUND(SUM(CASE WHEN t.status = 'COMPLETED' THEN 1 ELSE 0 END) * 100.0 / COUNT(*))
        FROM tasks t
        WHERE t.project_id = p.id
    ),
    0
);
