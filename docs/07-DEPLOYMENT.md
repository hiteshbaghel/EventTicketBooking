# Deployment

| Part | Service | Notes |
| --- | --- | --- |
| Frontend | Vercel | `VITE_API_BASE_URL`; rewrite all routes to index.html |
| Backend | Render (Docker) | `backend/Dockerfile` (`rootDir: backend`), health check `/api/health`, `-XX:MaxRAMPercentage=75.0` |
| Database | AWS RDS PostgreSQL | TLS (`?sslmode=require`), restricted security group, `Publicly accessible: Yes` if accessed from Render/outside VPC |

## Live URLs
- **Frontend (Vercel):** [ETB — Event Ticket Booking System](https://event-ticket-booking-etb.vercel.app/)
- **Backend API (Render):** [https://eventticketbooking-4.onrender.com](https://eventticketbooking-4.onrender.com)

## Environment variables (Render Web Service)
Set these in Render → Service → **Environment** (never commit real passwords or secrets to git):
- `DB_URL`: `jdbc:postgresql://database-2.cojyue66q7wr.us-east-1.rds.amazonaws.com:5432/postgres?sslmode=require`
- `DB_USER`: `postgres`
- `DB_PASSWORD`: `<RDS_MASTER_PASSWORD>`
- `FLYWAY_ENABLED`: `false` *(default in `backend/Dockerfile` for production so Spring Boot connects directly to AWS RDS without running Flyway migrations on startup; apply `V1__core.sql` manually on a brand-new DB)*
- `JWT_SECRET`: 32+ byte signing secret
- `ALLOWED_ORIGINS`: `https://event-ticket-booking-etb.vercel.app`
- `ADMIN_EMAIL` / `ADMIN_PASSWORD`: initial admin credentials

## CI/CD (GitHub Actions)
- Backend: on push, run tests; on main, deploy after tests pass.
- Frontend: on push, run tests and build; on main, deploy to Vercel.

## CORS
Allow only `https://event-ticket-booking-etb.vercel.app`.
