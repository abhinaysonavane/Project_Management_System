# Project Management System

**Company Project Management and Employee Task Tracking System**

## 1. Project Overview & Current Status

This repository contains a full-stack project management MVP for departments, users, projects, tasks, notifications, role-based workflows, and task-file attachments.

- **Frontend:** React 19, Vite 8, and Material UI
- **Backend:** Spring Boot 4.1.2 REST API on Java 21
- **Database:** MySQL 8.0
- **Authentication:** Stateless JWT bearer authentication
- **Authorization:** Method-level RBAC for `SUPER_ADMIN`, `ADMIN`, `PROJECT_MANAGER`, and `EMPLOYEE`
- **Attachments:** PDF, JPEG, PNG, and DOCX uploads for assigned employee tasks

### Current Handover Status

The MVP implementation is complete. Automated backend and frontend test suites pass, the frontend production build and ESLint checks pass, and the repository has no pending application-code or SQL implementation changes. Some Phase 2 modules and production-readiness items remain as documented below.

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
│   └── src/
│       ├── components/
│       ├── context/
│       ├── layouts/
│       ├── pages/
│       ├── routes/
│       ├── services/
│       └── test/
└── README.md
```

## 3. Implemented Features & Role-Based Access Control

### Role Summary

| Capability | SUPER_ADMIN | ADMIN | PROJECT_MANAGER | EMPLOYEE |
|---|---:|---:|---:|---:|
| Dashboard, projects, tasks, and notifications | Yes | Yes | Yes | Yes |
| Departments: view | Yes | Yes | No | No |
| Departments: create, update, delete | Yes | No | No | No |
| Users: list, create, update, deactivate | Yes | Yes | No | No |
| Projects: create or delete | Yes | Yes | No | No |
| Projects: update | Yes | Yes | Assigned-manager projects | No |
| Project team member add/remove/list | Yes | Yes | Yes | No |
| Tasks: create, update, delete | Yes | Yes | Yes | No |
| Employee task status/progress update | No | No | No | Assigned tasks only |
| Submit task for review / approve / request changes | Submit only as employee | No | Approve/request changes | Submit for review |
| Task attachments: upload | No | No | No | Assigned tasks only |
| Task attachments: list/download | Yes | Yes | Assigned project/tasks according to service rules | Assigned tasks only |

The frontend displays Dashboard, Projects, Tasks, and Notifications to every authenticated role. Departments and Users are frontend-restricted to `SUPER_ADMIN` and `ADMIN`.

### Core Modules

- **Authentication:** Login, bearer JWT issuance, `/api/auth/me`, current-session loading, logout, and protected routes.
- **Dashboard:** Role-aware project and task KPIs, overdue task count, recent activity, and project progress.
- **Departments:** Department listing and Super Admin department CRUD.
- **Users:** User creation and editing, role/department assignment, employee filtering, and user deactivation. The UI supports password updates during editing, but reactivation is not currently exposed.
- **Projects:** Create/update/delete, status and priority, department and project manager assignment, team-member drawer, available/current member management, and date validation.
- **Project completion:** Automatically calculated from the percentage of tasks in `COMPLETED` status and stored in `completion_percentage`.
- **Tasks:** Create, assign, update, delete, filter, track overdue work, update progress, submit for review, approve, and request changes.
- **Notifications:** Notification feed and unread/read state.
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

## 7. Testing & Build Verification

### Backend

From `project-management-backend`:

```powershell
.\mvnw.cmd test
```

Expected result: Maven `BUILD SUCCESS`, with 10 tests run and 0 failures/errors/skips.

### Frontend

From `project-management-frontend`:

```powershell
npm test
npm run lint
npm run build
```

Expected results:

- `npm test`: 2 test files passed, 12 tests passed.
- `npm run lint`: ESLint completes with no reported errors.
- `npm run build`: Vite production build succeeds.

The build currently reports a bundle-size warning because one JavaScript chunk is larger than 500 kB.

## 8. Known Limitations & Handover Notes

### User Reactivation / Password Reset UI

The `UserUpdateRequest` backend can change a password, and the Edit User modal can submit password updates, but a full reactivation workflow is not currently connected to the UI. Once a user is deactivated (`active = 0`), reactivate it directly in MySQL:

```sql
UPDATE users
SET active = 1
WHERE email = 'user@example.com';
```

Password changes or account updates should only be performed by authorized administrators. For direct database password resets, use the application's BCrypt password encoder rather than inserting a plaintext password.

### Schema-Only Phase 2 Modules

`database/schema.sql` contains tables/entities for:

- Comments
- Milestones
- Project/task documents
- Daily work updates
- Task status history
- Activity logs

Their complete APIs, UI workflows, and reporting views are pending. Some backend entity/repository support may exist, but do not treat these tables as completed end-user features.

### Operational and Production Readiness

- Task attachments are stored on the local disk under `uploads/` or `TASK_UPLOADS_DIR`; object/cloud storage is not configured.
- Database changes use manual SQL scripts. Flyway/Liquibase runtime migration management is not configured.
- Docker, Docker Compose, and environment-specific production deployment configuration are not included.
- There is no CI pipeline or end-to-end browser automation suite yet.
- Vite reports a JavaScript chunk greater than 500 kB; route/component code splitting is pending.
- Replace the seeded Super Admin credentials and configure secure production secrets before deployment.

## 9. Recommended Next Steps

1. Implement full user reactivation and password-reset flows with tested authorization.
2. Add comments, daily work updates, milestones, and project/task document workflows.
3. Add activity-log and task-status-history API/UI views.
4. Add backend integration tests for controller authorization and frontend tests for remaining pages and role workflows.
5. Introduce Flyway or another migration runner and add Docker/Docker Compose support.
6. Move attachments to configurable object storage for production and add backup/restore procedures.
7. Add CI for Maven tests, Vitest, ESLint, frontend builds, and end-to-end smoke tests.
8. Split large frontend routes and tune production bundle chunking.
