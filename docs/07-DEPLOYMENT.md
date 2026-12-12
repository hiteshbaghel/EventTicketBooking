# Deployment

| Part | Service | Notes |
| --- | --- | --- |
| Frontend | Vercel | `VITE_API_URL`; rewrite all routes to index.html |
| Backend | Render (Docker) or Heroku (paid) | Set JVM memory limits |
| Database | AWS RDS PostgreSQL | TLS, restricted security group, budget alert |

## Own domain (example)
- UI: tickets.hiteshbaghel.in
- API: api.tickets.hiteshbaghel.in (check that your backend plan supports custom domains)

## Environment variables
`DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `ALLOWED_ORIGINS`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`

## CI/CD (GitHub Actions)
- Backend: on push, run tests; on main, deploy after tests pass.
- Frontend: on push, run tests and build; on main, deploy to Vercel.

## CORS
Allow only `http://localhost:5173` and the production UI URL.
