# Project Management System

**Company Project Management and Employee Task Tracking System**

## 1. Project Overview & Current Status

This repository contains a full-stack project management system for departments, users, projects, tasks, milestones, project documents, comments, work updates, notifications, and role-based activity tracking.

- **Frontend:** React 19, Vite 8, and Material UI
- **Backend:** Spring Boot 4.1.2 REST API on Java 21
- **Database:** MySQL 8.0
- **Authentication:** Stateless JWT bearer authentication
- **Authorization:** Method-level RBAC for `SUPER_ADMIN`, `ADMIN`, `PROJECT_MANAGER`, and `EMPLOYEE`
- **Files:** PDF, JPEG, PNG, and DOCX task attachments and project documents, limited to 10 MB

### Current Handover Status

The project workflows, APIs, frontend views, automated tests, Docker Compose deployment, and CI checks are implemented. The schema was not changed for these features; it already contains the required tables. Review the operational notes below and replace all sample credentials before deployment.

## 2. Tech Stack & Repository Structure

| Area | Technology |
|---|---|
| Frontend | React 19.3, React Router 7, Material UI 9, Lucide React, Axios, Vite 8 |
| Backend | Spring Boot 4.1.2, Spring Web MVC, Spring Security, Spring Data JPA, Bean Validation |
| Database | MySQL 8.0 |
| Authentication | JWT with JJWT 0.12.6, BCrypt passwords, stateless sessions |
| Testing | Maven/Surefire/JUnit 5/Mockito on the backend; Vitest and Testing Library on the frontend |

```text
Project_Management_System/
├── database/
│   ├── schema.sql
│   ├── seed.sql
│   └── migrations/
│       ├── V2__project_completion_and_task_completed_at.sql
│       └── V3__task_attachments.sql
├── project-management-backend/
│   ├── mvnw.cmd
│   ├── pom.xml
│   ├── .env.example
│   ├── Dockerfile
│   └── src/
│       ├── main/java/com/manasvi/project_management_backend/
│       │   ├── config/
│       │   ├── controller/
│       │   ├── dto/
│       │   ├── entity/
│       │   ├── exception/
│       │   ├── mapper/
│       │   ├── repository/
│       │   ├── security/
│       │   └── service/
│       ├── main/resources/application.properties
│       └── test/java/
├── project-management-frontend/
│   ├── package.json
│   ├── Dockerfile
│   ├── nginx.conf
│   └── src/
│       ├── components/
│       ├── context/
│       ├── layouts/
│       ├── pages/
│       ├── routes/
│       ├── services/
│       └── test/
├── .github/workflows/ci.yml
├── docker-compose.yml
├── .env.example
└── README.md
```

## 3. Implemented Features & Role-Based Access Control

### Role Summary

| Capability | SUPER_ADMIN | ADMIN | PROJECT_MANAGER | EMPLOYEE |
|---|---:|---:|---:|---:|
| Dashboard, projects, tasks, notifications, activity log | Yes | Yes | Yes | Yes |
| Departments: view | Yes | Yes | No | No |
| Departments: create, update, delete | Yes | No | No | No |
| Users: list, create, update, deactivate | Yes | Yes | No | No |
| Projects: create or delete | Yes | Yes | No | No |
| Projects: update | Yes | Yes | Assigned-manager projects | No |
| Project team member add/remove/list | Yes | Yes | Yes | No |
| Milestones: list | Yes | Yes | Assigned projects | Member projects |
| Milestones: create/update/complete/delete | Yes | Yes | Assigned projects | No |
| Project documents: list/download | Yes | Yes | Assigned projects | Member projects |
| Project documents: upload/delete | Yes | Yes | Assigned projects | No |
| Activity log | All activity | All activity | Assigned projects | Own/member/assigned activity |
| Task status history | All tasks | All tasks | Assigned projects | Assigned tasks |
| Tasks: create, update, delete | Yes | Yes | Yes | No |
| Employee task status/progress update | No | No | No | Assigned tasks only |
| Submit task for review / approve / request changes | Submit only as employee | No | Approve/request changes | Submit for review |
| Task attachments: upload | No | No | No | Assigned tasks only |
| Task attachments: list/download | Yes | Yes | Assigned project/tasks according to service rules | Assigned tasks only |

The frontend displays Dashboard, Projects, Tasks, Activity Log, and Notifications to every authenticated role. Departments and Users are frontend-restricted to `SUPER_ADMIN` and `ADMIN`.

### Core Modules

- **Authentication:** Login, bearer JWT issuance, `/api/auth/me`, current-session loading, logout, and protected routes.
- **Dashboard:** Role-aware project and task KPIs, overdue task count, recent activity, and project progress.
- **Departments:** Department listing and Super Admin department CRUD.
- **Users:** User creation and editing, role/department assignment, employee filtering, and user deactivation. The UI supports password updates during editing, but reactivation is not currently exposed.
- **Projects:** Create/update/delete, status and priority, department and project manager assignment, team-member drawer, available/current member management, and date validation.
- **Milestones and project documents:** Project milestones with completion tracking; project file upload, download, and deletion with role-aware controls.
- **Comments and work updates:** Project/task comments and daily work updates.
- **Project completion:** Automatically calculated from the percentage of tasks in `COMPLETED` status and stored in `completion_percentage`.
- **Tasks:** Create, assign, update, delete, filter, track overdue work, update progress, submit for review, approve, and request changes.
- **Notifications:** Notification feed and unread/read state.
- **Activity and history:** Role-filtered activity log and task status transitions with timestamps, actor, and review remarks.
- **Task attachments:** Employee upload for assigned tasks; list/download for authorized users. Allowed formats are `.pdf`, `.jpg`, `.jpeg`, `.png`, and `.docx`. Uploads are limited to 10 MB through Spring configuration, and extension plus MIME type must match an allowed pair.

## 4. Prerequisites

| Requirement | Version |
|---|---|
| Java JDK | 21 or newer |
| Maven | Maven Wrapper included; use `mvnw.cmd` on Windows |
| Node.js | `^20.19.0` or `>=22.12.0` for Vite 8 |
| npm | npm supplied with the selected Node.js installation |
| MySQL | 8.0 or newer |

Verify the local tools:

```powershell
java -version
.\project-management-backend\mvnw.cmd -version
node --version
npm --version
mysql --version
```

## 5. Step-by-Step Local Setup Guide

Run commands from Windows PowerShell.

### Database Setup

1. Start MySQL 8.0 or newer.
2. Open MySQL Workbench, the MySQL CLI, or another client.
3. Run the complete [database/schema.sql](database/schema.sql) script to create `project_management_db`, all base tables, and the final project/task attachment columns.
4. Run [database/seed.sql](database/seed.sql) to seed roles, permissions, role mappings, and the Super Admin account.

For a **fresh local database**, the required order is:

```text
database/schema.sql
database/seed.sql
```

The migration files are for upgrading an existing database created before the corresponding additions:

```text
database/migrations/V2__project_completion_and_task_completed_at.sql
database/migrations/V3__task_attachments.sql
```

Run them in that exact migration order only if those columns/tables are not already present. Do not run V2 or V3 again against a database created by the current `schema.sql`, because the schema already contains their changes.

### Backend Setup

1. Open PowerShell in the backend directory:

```powershell
cd project-management-backend
```

2. Copy the environment template:

```powershell
Copy-Item .env.example .env
```

3. Edit `.env` and set:

```dotenv
DB_URL=jdbc:mysql://localhost:3306/project_management_db
DB_USERNAME=your_mysql_username
DB_PASSWORD=your_mysql_password
JWT_SECRET=<generated-256-bit-secret>
JWT_EXPIRATION_MS=86400000
```

Generate a 256-bit Base64 secret in PowerShell:

```powershell
$bytes = [byte[]]::new(32)
[Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
[Convert]::ToBase64String($bytes)
```

Copy the generated value into `JWT_SECRET`. `JWT_EXPIRATION_MS` is 24 hours in milliseconds. The optional task-upload setting is:

```dotenv
TASK_UPLOADS_DIR=uploads/tasks
```

`application.properties` defaults `app.uploads.tasks-dir` to `uploads/tasks`, relative to the backend working directory. The backend creates task-specific subdirectories as needed.
Project documents use `PROJECT_UPLOADS_DIR` (default `uploads/projects`).

### Running the Backend

From `project-management-backend`:

```powershell
.\mvnw.cmd spring-boot:run
```

The API listens on `http://localhost:8080`. CORS is configured for `http://localhost:5173`.

### Running the Frontend

Open a second PowerShell window:

```powershell
cd project-management-frontend
npm install
npm run dev
```

Open `http://localhost:5173`.

### Docker Compose Setup

From the repository root, copy the root template and replace every sample password/secret:

```powershell
Copy-Item .env.example .env
$bytes = [byte[]]::new(32)
[Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
[Convert]::ToBase64String($bytes)
```

Set `JWT_SECRET` to the generated Base64 value and set strong unique database passwords in `.env`. Then build and start the stack:

```powershell
docker compose up --build -d
docker compose ps
```

Open `http://localhost:8081` (or the configured `FRONTEND_PORT`). MySQL initializes a fresh volume from `database/schema.sql` and `database/seed.sql`; subsequent starts reuse the named volumes. Backend task attachments and project documents persist in `backend_uploads`. To stop without deleting data, run `docker compose down`. Do not remove volumes unless you intend to delete the database and uploaded documents. Change the seeded administrator password before exposing the service.

### Default Seeded Login

Use the seeded Super Admin account:

```text
Email: superadmin@manasvi.com
Password: SuperAdmin@123
```

**Security warning:** Change this credential immediately before production use or after initial handover testing.

## 6. API Overview

All endpoints use JSON unless otherwise noted. Except for login, requests require `Authorization: Bearer <token>`.

| Endpoint Group | Main Operations |
|---|---|
| `/api/auth` | `POST /api/auth/login`; `GET /api/auth/me` |
| `/api/departments` | List/get departments; Super Admin create/update/delete |
| `/api/users` | Super Admin/Admin list/get/create/update/deactivate users |
| `/api/projects` | List/get projects; create/delete for Super Admin/Admin; update for Super Admin/Admin/Project Manager; add/remove/list team members |
| `/api/tasks` | List/get/create/update/delete tasks; employee status/progress updates; Project Manager approve/request changes |
| `/api/projects/{projectId}/milestones` | List/create/update/complete/delete milestones |
| `/api/projects/{projectId}/documents` | List/upload/delete project documents; `GET /{documentId}/download` |
| `/api/activity-logs` | Read activity with optional `projectId`, `taskId`, and `userId` filters |
| `/api/tasks/{taskId}/status-history` | Read task status transitions, actor, timestamps, and remarks |
| `/api/projects/{projectId}/comments`, `/api/tasks/{taskId}/comments` | List and create project/task comments |
| `/api/daily-updates` | List and create daily work updates |
| `/api/tasks/{taskId}/attachments` | Employee upload; authorized list/download by attachment ID |
| `/api/notifications` | List the authenticated user's notifications; mark a notification read |
| `/api/reports/summary` | Role-aware dashboard project and task summary |

Representative project attachment endpoints:

- `POST /api/tasks/{taskId}/attachments`
- `GET /api/tasks/{taskId}/attachments`
- `GET /api/tasks/{taskId}/attachments/{attachmentId}/download`

Representative task workflow endpoints:

- `PATCH /api/tasks/{id}/status`
- `POST /api/tasks/{id}/approve`
- `POST /api/tasks/{id}/request-changes`

Project document uploads accept `.pdf`, `.jpg`, `.jpeg`, `.png`, and `.docx` up to 10 MB, with UUID-generated local storage names.

## 7. Testing & Build Verification

### Backend

From `project-management-backend`:

```powershell
.\mvnw.cmd test
```

Expected result: Maven `BUILD SUCCESS`, with 46 tests run and 0 failures/errors/skips.

### Frontend

From `project-management-frontend`:

```powershell
npm test
npm run lint
npm run build
```

Expected results:

- `npm test`: 7 test files passed, 40 tests passed.
- `npm run lint`: ESLint completes with no reported errors.
- `npm run build`: Vite production build succeeds with no chunk-size warnings above 500 kB. Routes are lazy-loaded and split into smaller chunks.

## 8. Known Limitations & Handover Notes

### User Reactivation / Password Reset UI

The `UserUpdateRequest` backend can change a password, and the Edit User modal can submit password updates, but a full reactivation workflow is not currently connected to the UI. Once a user is deactivated (`active = 0`), reactivate it directly in MySQL:

```sql
UPDATE users
SET active = 1
WHERE email = 'user@example.com';
```

Password changes or account updates should only be performed by authorized administrators. For direct database password resets, use the application's BCrypt password encoder rather than inserting a plaintext password.

### Operational and Production Readiness

- Task attachments and project documents use local/container volume storage. For multi-instance deployments, configure shared/object storage and backups.
- The database uses the checked-in schema/seed scripts on first Compose initialization; Flyway/Liquibase runtime migrations are not configured.
- The Compose stack is a deployment baseline, not a substitute for TLS termination, secret management, monitoring, database backups, and environment-specific hardening.
- CI runs backend tests, frontend tests, ESLint, and a production frontend build on pushes and pull requests. Browser end-to-end tests are not configured.
- Replace the seeded Super Admin credentials and configure strong unique secrets before deployment.

## 9. Recommended Next Steps

1. Add user reactivation/password-reset workflows and broader controller integration tests.
2. Introduce managed schema migrations and configure operational monitoring/backup/restore.
3. Move uploads to shared/object storage for horizontally scaled deployments.
4. Add browser end-to-end smoke tests and production-specific deployment hardening.
