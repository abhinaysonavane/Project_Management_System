USE project_management_db;

INSERT INTO roles (name, description) VALUES
    ('SUPER_ADMIN', 'Full system administration access'),
    ('ADMIN', 'Administrative access for organization operations'),
    ('PROJECT_MANAGER', 'Manages assigned projects and teams'),
    ('EMPLOYEE', 'Works on assigned projects and tasks')
ON DUPLICATE KEY UPDATE
    description = VALUES(description);

INSERT INTO permissions (name, description) VALUES
    ('DEPARTMENT_MANAGE', 'Create, update, and deactivate departments'),
    ('USER_MANAGE', 'Create, update, and deactivate users'),
    ('ROLE_MANAGE', 'Manage roles and role permissions'),
    ('PROJECT_MANAGE', 'Manage projects'),
    ('PROJECT_VIEW', 'View projects'),
    ('TASK_MANAGE', 'Create, update, assign, and review tasks'),
    ('TASK_VIEW', 'View assigned tasks'),
    ('TASK_UPDATE', 'Update progress and submit work')
ON DUPLICATE KEY UPDATE
    description = VALUES(description);

INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p
WHERE r.name = 'SUPER_ADMIN';

INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p
WHERE r.name = 'ADMIN'
  AND p.name IN (
      'DEPARTMENT_MANAGE', 'USER_MANAGE', 'PROJECT_MANAGE',
      'PROJECT_VIEW', 'TASK_MANAGE', 'TASK_VIEW', 'TASK_UPDATE'
  );

INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p
WHERE r.name = 'PROJECT_MANAGER'
  AND p.name IN ('PROJECT_MANAGE', 'PROJECT_VIEW', 'TASK_MANAGE', 'TASK_VIEW', 'TASK_UPDATE');

INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p
WHERE r.name = 'EMPLOYEE'
  AND p.name IN ('PROJECT_VIEW', 'TASK_VIEW', 'TASK_UPDATE');

INSERT INTO users (
    role_id,
    employee_code,
    first_name,
    last_name,
    email,
    password_hash,
    active
)
SELECT
    r.id,
    'SUPER-ADMIN-001',
    'Super',
    'Admin',
    'superadmin@manasvi.com',
    '$2a$10$2bs/MNXwa4kpdJ4fUtnYyu3eEfbDgbv2ec5GBNCmOjoqBneehGcsi',
    TRUE
FROM roles r
WHERE r.name = 'SUPER_ADMIN'
ON DUPLICATE KEY UPDATE
    role_id = VALUES(role_id),
    employee_code = VALUES(employee_code),
    first_name = VALUES(first_name),
    last_name = VALUES(last_name),
    password_hash = VALUES(password_hash),
    active = TRUE;
