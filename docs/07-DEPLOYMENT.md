# Deployment

| Part | Service | Repository | Notes |
| --- | --- | --- | --- |
| Frontend | Vercel | [hiteshbaghel/EventTicketBookingFrontend](https://github.com/hiteshbaghel/EventTicketBookingFrontend) | `VITE_API_BASE_URL`; rewrite all routes to `index.html` |
| Backend | Render (Docker) | [hiteshbaghel/EventTicketBooking](https://github.com/hiteshbaghel/EventTicketBooking) | `backend/Dockerfile` (`rootDir: backend`), health check `/api/health`, keep-alive `/api/ping`, `-XX:MaxRAMPercentage=75.0` |
| Database | AWS RDS PostgreSQL | — | Mandatory TLS/SSL (`?sslmode=require`), restricted security group, `Publicly accessible: Yes` for Render connectivity |

## Live URLs & Repositories
- **Frontend (Vercel):** [ETB — Event Ticket Booking System](https://event-ticket-booking-etb.vercel.app/) ([Frontend Repo](https://github.com/hiteshbaghel/EventTicketBookingFrontend))
- **Backend API (Render):** [https://eventticketbooking-4.onrender.com](https://eventticketbooking-4.onrender.com) ([Backend Repo](https://github.com/hiteshbaghel/EventTicketBooking))

## Secure Cloud Connectivity
- **Vercel ↔ Render:** HTTPS transport with strict CORS (`https://event-ticket-booking-etb.vercel.app` only) and stateless JWT authentication.
- **Render ↔ AWS RDS PostgreSQL:** Encrypted data in transit over the public internet using JDBC PostgreSQL TLS/SSL (`?sslmode=require`) and AWS RDS security group rules.

## Environment variables (Render Web Service)
Set these in Render → Service → **Environment** (never commit real passwords or secrets to git):
- `DB_URL`: `jdbc:postgresql://<RDS_ENDPOINT>:5432/<DB_NAME>?sslmode=require`
- `DB_USER`: `<RDS_MASTER_USERNAME>`
- `DB_PASSWORD`: `<RDS_MASTER_PASSWORD>`
- `FLYWAY_ENABLED`: `true` *(configured directly in `application.properties` with `spring.flyway.baseline-on-migrate=true` so fresh AWS RDS instances automatically run `V1__core.sql` while pre-populated schemas baseline safely)*
- `JWT_SECRET`: 32+ byte signing secret
- `ALLOWED_ORIGINS`: `https://event-ticket-booking-etb.vercel.app`
- `ADMIN_EMAIL` / `ADMIN_PASSWORD`: initial admin credentials

## CI/CD (GitHub Actions)
- Backend: on push, run tests; on main, deploy after tests pass.
- Frontend: on push, run tests and build; on main, deploy to Vercel.

## CORS
Allow only `https://event-ticket-booking-etb.vercel.app`.
