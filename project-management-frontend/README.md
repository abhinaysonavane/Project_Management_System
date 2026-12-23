# Project Management System Frontend

React.js 19, Vite 8, Material UI 9, `lucide-react`, and Axios frontend for the Project Management System. Authenticated routes expose role-aware dashboards, projects, tasks, milestones, project documents, comments, daily work updates, notifications, activity logs, and task status history.

## Local Development

Use Node.js `^20.19.0` or `>=22.12.0`. From this directory, install the lockfile dependencies and start Vite:

```powershell
npm ci
npm run dev
```

The frontend is available at `http://localhost:5173`. The API base URL defaults to `http://localhost:8080/api`; set `VITE_API_BASE_URL` in the Vite environment when using a different API origin. No frontend `.env.example` is present; do not commit local `.env` files.

## Scripts

| Command | Purpose |
|---|---|
| `npm run dev` | Start the Vite development server |
| `npm test` | Run Vitest tests |
| `npm run lint` | Run ESLint |
| `npm run build` | Create the production build in `dist/` |
| `npm run preview` | Preview the production build locally |

Routes use `React.lazy` and `Suspense`. The verified production build has no chunk-size warning above 500 kB; the largest JavaScript chunk is **375.54 kB**.

## Tests

```powershell
npm test
npm run lint
npm run build
```

The verified frontend suite contains **40 passing tests across 7 test files**, covering authentication/pages, users, notifications, project resources, comments/daily updates, task attachments, and activity/status history.

## Docker and CI

The frontend `Dockerfile` builds static assets with Node.js 22 and serves them from Nginx. [`nginx.conf`](nginx.conf) supports SPA history routes and proxies `/api/` to the Compose backend. From the repository root, set root `.env` values based on `.env.example` and run:

```powershell
docker compose up --build
```

The frontend is served at `http://localhost:8081` by default (`FRONTEND_PORT` can change the host port). GitHub Actions runs `npm ci`, `npm test`, `npm run lint`, and `npm run build` on pushes and pull requests. See [the root README](../README.md) for the complete application and deployment guide.
