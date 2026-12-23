# Project Management System Backend

Spring Boot 4.1.2 REST API running on Java 21. It uses Spring Security, stateless JWT authentication, Spring Data JPA, MySQL 8.0, Bean Validation, and method-level RBAC for `SUPER_ADMIN`, `ADMIN`, `PROJECT_MANAGER`, and `EMPLOYEE`.

## Local Development

Initialize a local MySQL database with `database/schema.sql`, followed by `database/seed.sql`. From this directory, copy the example environment file and set local database credentials and a fresh JWT secret:

```powershell
Copy-Item .env.example .env
```

| Variable | Required | Description |
|---|---:|---|
| `DB_URL` | Yes | JDBC URL for `project_management_db`, e.g. `jdbc:mysql://localhost:3306/project_management_db` |
| `DB_USERNAME` | Yes | MySQL application username |
| `DB_PASSWORD` | Yes | MySQL application password |
| `JWT_SECRET` | Yes | Secret used to sign JWTs; use a randomly generated secret of at least 32 bytes |
| `JWT_EXPIRATION_MS` | No | Token lifetime in milliseconds; defaults to `86400000` (24 hours) |
| `TASK_UPLOADS_DIR` | No | Task attachment directory; defaults to `uploads/tasks` |
| `PROJECT_UPLOADS_DIR` | No | Project document directory; defaults to `uploads/projects` |

Keep `.env` private and uncommitted. Start the API:

```powershell
.\mvnw.cmd spring-boot:run
```

The API listens on `http://localhost:8080`. Multipart uploads accept PDF, JPEG, PNG, or DOCX files up to 10 MB.

## API Areas

- Authentication: `POST /api/auth/login`, `GET /api/auth/me`
- Users/departments: role-protected administration, including `PATCH /api/users/{id}/status`
- Projects: team members, milestones (`/api/projects/{projectId}/milestones`), project documents (`/api/projects/{projectId}/documents`), and project comments
- Tasks: multi-assignee workflows, task comments, attachments, and `GET /api/tasks/{taskId}/status-history`
- Daily work updates: `GET/POST /api/daily-updates`
- Activity: role-scoped `GET /api/activity-logs` with optional `projectId`, `taskId`, and `userId` filters
- Dashboard and notifications: `GET /api/reports/summary`, `/api/notifications`

Project document downloads use `GET /api/projects/{projectId}/documents/{documentId}/download`. Milestone completion accepts `PATCH /api/projects/{projectId}/milestones/{milestoneId}` with a `completed` boolean.

## Tests and Packaging

```powershell
.\mvnw.cmd test
.\mvnw.cmd -DskipTests package
```

The verified suite has **46 passing tests** with no failures, errors, or skips. It includes Mockito service tests, method-security checks in `ControllerAuthorizationTest`, and a Spring application-context test using an isolated in-memory H2 database; application runtime uses MySQL.

## Docker

The backend `Dockerfile` builds a Java 21 executable JAR in a Maven stage and runs it in a Java 21 JRE image as a non-root user. For the complete MySQL/backend/frontend stack, configure the root `.env.example` values in an untracked root `.env` and run `docker compose up --build` from the repository root. Docker Compose persists database and upload data in named volumes.

GitHub Actions runs backend tests on pushes and pull requests. See [the root README](../README.md) for the full setup, endpoint/RBAC details, Compose configuration, and CI workflow.
