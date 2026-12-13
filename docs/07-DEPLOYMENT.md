# Deployment

| Part | Service | Notes |
| --- | --- | --- |
| Frontend | Vercel | `VITE_API_BASE_URL`; rewrite all routes to index.html |
| Backend | Render (Docker) | `backend/Dockerfile` (`rootDir: backend`), health check `/api/health`, `-XX:MaxRAMPercentage=75.0` |
| Database | Render PostgreSQL | Use **Internal Database URL** on Render Web Service; **External Database URL** (`?sslmode=require`) from local tools |

## Own domain
- UI: `https://eventticketbooking.hiteshbaghel.in`
- API: Render Web Service URL (or custom API domain)

## Environment variables (Render Web Service)
Set these in Render → Service → **Environment** (never commit real passwords or secrets to git):
- `DATABASE_URL`: Render PostgreSQL **Internal Database URL** (`postgresql://<user>:<password>@<internal-host>/eventticketdb`) — `docker-entrypoint.sh` automatically converts it to JDBC `DB_URL`, `DB_USER`, and `DB_PASSWORD` (or set `DB_URL`, `DB_USER`, `DB_PASSWORD` directly).
- `JWT_SECRET`: 32+ byte signing secret
- `ALLOWED_ORIGINS`: `http://localhost:5173,https://eventticketbooking.hiteshbaghel.in`
- `ADMIN_EMAIL` / `ADMIN_PASSWORD`: initial admin credentials

## CI/CD (GitHub Actions)
- Backend: on push, run tests; on main, deploy after tests pass.
- Frontend: on push, run tests and build; on main, deploy to Vercel.

## CORS
Allow only `http://localhost:5173` and `https://eventticketbooking.hiteshbaghel.in`.
