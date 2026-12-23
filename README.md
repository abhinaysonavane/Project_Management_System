# Project Management System

**Company Project Management and Employee Task Tracking System**

## 1. Project Overview & Current Status

This repository contains a full-stack project management system for departments, users, projects, tasks, milestones, project documents, comments, daily work updates, notifications, and role-based activity tracking.

- **Frontend:** React.js 19, Vite 8, Material UI, and `lucide-react`
- **Backend:** Java 21, Spring Boot 4.1.2 REST API
- **Database:** MySQL 8.0; H2 for the isolated Spring application-context test
- **Authentication:** Stateless JWT bearer authentication
- **Authorization:** Method-level RBAC for `SUPER_ADMIN`, `ADMIN`, `PROJECT_MANAGER`, and `EMPLOYEE`
- **Files:** PDF, JPEG, PNG, and DOCX task attachments and project documents, limited to 10 MB
- **Deployment:** Multi-stage backend/frontend Docker images, Nginx, Docker Compose, and GitHub Actions CI

### Project Status

The documented application workflows, APIs, frontend views, automated checks, and Compose deployment are implemented. The existing database schema includes the required feature tables and was not changed. Configure secrets and review the deployment checklist before exposing an instance.

## 2. Tech Stack & Repository Structure

| Area | Technology |
|---|---|
| Frontend | React.js 19.3, React Router 7, Material UI 9, `lucide-react`, Axios, Vite 8 |
| Backend | Java 21, Spring Boot 4.1.2, Spring Web MVC, Spring Security, Spring Data JPA, Bean Validation |
| Database | MySQL 8.0; H2 for an isolated application-context test |
| Authentication | JWT with JJWT 0.12.6, BCrypt passwords, stateless sessions |
| Testing | Maven/Surefire/JUnit 5/Mockito on the backend; Vitest and Testing Library on the frontend |
| Containers and CI | Multi-stage Docker builds, Nginx, Docker Compose, GitHub Actions |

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
| Users: list, create, edit, activate/deactivate | Yes | Yes | No | No |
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
| Task attachments: list/download | Yes | Yes | Assigned project | Assigned tasks only |

The frontend displays Dashboard, Projects, Tasks, Activity Log, and Notifications to every authenticated role. Departments and Users are frontend-restricted to `SUPER_ADMIN` and `ADMIN`.

### Core Modules

- **Authentication:** Login, bearer JWT issuance, `/api/auth/me`, current-session loading, logout, and protected routes.
- **Dashboard:** Role-aware project and task KPIs, overdue task count, recent activity, and project progress.
- **Departments:** Department listing and Super Admin department CRUD.
- **Users:** User creation/editing, role and department assignment, optional password reset through the edit flow (BCrypt encoded), and role-authorized activation/deactivation with `PATCH /api/users/{id}/status`.
- **Projects:** Create/update/delete, status and priority, department and project manager assignment, team-member drawer, available/current member management, and date validation.
- **Milestones and project documents:** Project milestones with completion tracking; project file upload, download, and deletion with role-aware controls.
- **Comments and work updates:** Project/task comments and daily work updates.
- **Project completion:** Automatically calculated from the percentage of tasks in `COMPLETED` status and stored in `completion_percentage`.
- **Tasks:** Create, assign, update, delete, filter, track overdue work, update progress, and use the `UNDER_REVIEW` → approve/request-changes manager review workflow.
- **Notifications:** Notification feed and unread/read state; the page is protected by an error boundary and validates response payloads before rendering or updating state.
- **Activity and history:** Role-filtered activity log and task status transitions with timestamps, actor, and review remarks.
- **Task attachments:** Employee upload for assigned tasks; list/download for authorized users. Allowed formats are `.pdf`, `.jpg`, `.jpeg`, `.png`, and `.docx`. Uploads are limited to 10 MB through Spring configuration, and extension plus MIME type must match an allowed pair.

## 4. Prerequisites

| Requirement | Version |
|---|---|
| Java JDK | 21 |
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

3. Edit `.env` using the actual local MySQL credentials and a newly generated JWT key:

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

Copy the generated value into `JWT_SECRET`. `JWT_EXPIRATION_MS` is 24 hours in milliseconds. Optional file storage settings are:

```dotenv
TASK_UPLOADS_DIR=uploads/tasks
PROJECT_UPLOADS_DIR=uploads/projects
```

`TASK_UPLOADS_DIR` and `PROJECT_UPLOADS_DIR` default to `uploads/tasks` and `uploads/projects`, respectively, relative to the backend working directory. The backend creates project/task-specific subdirectories as needed.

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

Open `http://localhost:5173`. The API base defaults to `http://localhost:8080/api`; set `VITE_API_BASE_URL` at Vite build/dev time to use another API base URL.

### Docker Compose Setup

From the repository root, copy the root environment template and provide strong, unique database passwords and a generated JWT secret. `.env` is ignored by Git; never commit it.

```powershell
Copy-Item .env.example .env
$bytes = [byte[]]::new(32)
[Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
[Convert]::ToBase64String($bytes)
```

Set `JWT_SECRET` to the generated Base64 value in `.env`, then build and start the stack:

```powershell
docker compose up --build
```

Open `http://localhost:8081` (or the configured `FRONTEND_PORT`). `docker-compose.yml` builds the backend and frontend using their respective multi-stage `Dockerfile`s; Nginx serves the SPA and proxies `/api/` requests to the backend. MySQL initializes a fresh volume from `database/schema.sql` and `database/seed.sql`; initialization scripts run only when the database volume is first created. Database contents and uploaded documents persist in named volumes. Stop services with `docker compose down`; do not remove volumes unless you intend to delete persisted data.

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
| `/api/users` | Super Admin/Admin list/get/create/update users; `PATCH /{id}/status` activates or deactivates (`{"active":true|false}`); `PATCH /{id}/deactivate` deactivates |
| `/api/projects` | List/get projects; create/delete for Super Admin/Admin; update for Super Admin/Admin/Project Manager; add/remove/list team members |
| `/api/tasks` | List/get/create/update/delete tasks; employee status/progress updates; Project Manager approve/request changes |
| `/api/projects/{projectId}/milestones` | List/create/update/delete milestones; `PATCH /{milestoneId}` (or `/completion`) toggles completion |
| `/api/projects/{projectId}/documents` | List/upload/delete project documents; `GET /{documentId}/download` downloads a document |
| `/api/activity-logs` | Read activity with optional `projectId`, `taskId`, and `userId` filters |
| `/api/tasks/{taskId}/status-history` | Read task status transitions, actor, timestamps, and remarks |
| `/api/projects/{projectId}/comments`, `/api/tasks/{taskId}/comments` | List and create project/task comments |
| `/api/daily-updates` | List and create daily work updates (the actual controller route; not `/api/daily-work-updates`) |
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
Project comments are available to administrators and project managers; task comments are available to all four roles subject to task-level access checks. Only employees create daily work updates; authorized roles can list updates subject to service-level RBAC.

## 7. Testing & Build Verification

### Backend

From `project-management-backend`:

```powershell
.\mvnw.cmd test
```

Expected result: Maven `BUILD SUCCESS`, with 46 tests run and 0 failures/errors/skips.
The suite includes Mockito service tests, `ControllerAuthorizationTest`, and a Spring context test configured with an isolated in-memory H2 database.

Backend packaging can also be verified with:

```powershell
.\mvnw.cmd -DskipTests package
```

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

## 8. CI and Production Deployment Notes

`.github/workflows/ci.yml` runs on pushes and pull requests. It uses Java 21 for `./mvnw test`, then Node.js 22 with `npm ci`, `npm test`, `npm run lint`, and `npm run build`.

React routes are loaded with `React.lazy` and `Suspense`. The verified largest production JavaScript chunk is **375.54 kB**, below Vite's 500 kB warning threshold.

Before a production deployment:

- Change the seeded Super Admin password (`superadmin@manasvi.com` / `SuperAdmin@123`) immediately.
- Use strong, unique secrets and keep `.env` out of version control.
- Terminate TLS at an appropriately configured reverse proxy/load balancer, and configure monitoring and database backups.
- The Compose setup persists MySQL data and local uploads in Docker volumes. Back these up; use shared/object storage if running multiple backend instances.
- Apply the additive V2/V3 SQL migrations only when upgrading databases that do not yet contain those changes. For a fresh database use the current `schema.sql`, then `seed.sql`; runtime Flyway/Liquibase migrations are not configured.
