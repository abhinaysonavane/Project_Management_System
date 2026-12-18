# Project Management System Frontend

This module contains the React 19, Vite 8, and Material UI frontend for the Project Management System.

It provides login, protected role-aware routes, dashboard KPIs, departments, users, projects, tasks, notifications, project team management, and task attachment controls.

## Local Development

Use Node.js `^20.19.0` or `>=22.12.0`:

```powershell
npm install
npm run dev
```

The frontend uses `http://localhost:5173` and expects the backend at `http://localhost:8080`.

## Verification

```powershell
npm test
npm run lint
npm run build
```

See the root [README](../README.md) for complete setup, database, environment, API, RBAC, and handover documentation.
