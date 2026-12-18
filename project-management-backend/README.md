# Project Management System Backend

This module contains the Spring Boot 4.1.2 REST API for the Project Management System. It uses Java 21, Spring Security, JWT authentication, Spring Data JPA, MySQL, and role-based authorization.

## Local Development

Copy `.env.example` to `.env`, configure the database and JWT values, and start the API:

```powershell
Copy-Item .env.example .env
.\mvnw.cmd spring-boot:run
```

The API runs on `http://localhost:8080`.

## Verification

```powershell
.\mvnw.cmd test
```

See the root [README](../README.md) for complete setup, database, environment, API, RBAC, testing, and handover documentation.
