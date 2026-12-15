# Event Ticket Booking System

Full-stack Event Ticket Booking System built with a strict **Test-Driven Development (Red → Green → Refactor)** workflow and deployed across a decoupled 3-tier cloud architecture (**Vercel + Render + AWS RDS PostgreSQL**) with end-to-end encrypted communication.

## Live Deployments & Source Repositories

| Layer | Platform | Live URL | Source Code | Stack |
| --- | --- | --- | --- | --- |
| **Frontend** | **Vercel** | [ETB — Event Ticket Booking System](https://event-ticket-booking-etb.vercel.app/) | [hiteshbaghel/EventTicketBookingFrontend](https://github.com/hiteshbaghel/EventTicketBookingFrontend) | React, Vite, Tailwind CSS |
| **Backend API** | **Render (Docker)** | [https://eventticketbooking-4.onrender.com](https://eventticketbooking-4.onrender.com) | [hiteshbaghel/EventTicketBooking](https://github.com/hiteshbaghel/EventTicketBooking) | Java 21, Spring Boot 4.2, Spring Security (JWT), Spring Data JPA |
| **Database** | **AWS RDS** | Managed PostgreSQL (TLS/SSL `sslmode=require`) | Flyway `V1__core.sql` + JPA Entities | PostgreSQL 16+, HikariCP, Hibernate Validation |

> **Admin Credentials (For Admin Dashboard Verification):**
> - **Email:** `hiteshbaghel03@gmail.com`
> - **Password:** `Hitesh123`
> - Sign in at [ETB — Event Ticket Booking System](https://event-ticket-booking-etb.vercel.app/) to access the **Admin Console (`/admin`)** and manage events/seats, or register a standard user account to test event booking and cancellation.

## Cloud Architecture & Secure Connectivity

```text
  [ React + Tailwind SPA ]        HTTPS + Strict CORS + JWT         [ Spring Boot 4.2 API ]         JDBC over TLS/SSL         [ AWS RDS PostgreSQL ]
     Hosted on Vercel        ──────────────────────────────────►     Render Docker Container    ──────────────────────────►    Managed Cloud DB
  (event-ticket-booking-etb)                                        (eventticketbooking-4)         (?sslmode=require)
```

- **Frontend → Backend (Vercel to Render):** All API calls travel over HTTPS with a strict CORS allowlist locked to `https://event-ticket-booking-etb.vercel.app`, stateless HMAC-SHA JWT (`Authorization: Bearer <token>`), and `X-Request-Id` request tracing.
- **Backend → Database (Render to AWS RDS PostgreSQL):** Spring Boot runs inside a non-root multi-stage Alpine Docker container on Render and communicates with AWS RDS PostgreSQL over the internet exclusively via **mandatory TLS/SSL encryption (`?sslmode=require`)**, backed by HikariCP pooling and Hibernate schema validation (`ddl-auto=validate`).
- **Concurrency & Data Integrity:** Seat reservations, seat additions, and cancellations execute inside `@Transactional` boundaries with `PESSIMISTIC_WRITE` row locks (`SELECT ... FOR UPDATE`), `BigDecimal` pricing, and UTC `Instant` timestamps.

---

## Documents
1. [Requirements](docs/01-REQUIREMENTS.md)
2. [Architecture](docs/02-ARCHITECTURE.md)
3. [Database schema](docs/03-DATABASE_SCHEMA.md)
4. [API summary](docs/04-API.md)
5. [TDD, SOLID and patterns](docs/05-TDD_AND_DESIGN.md)
6. [Execution plan](docs/06-EXECUTION_PLAN.md)
7. [Deployment guide](docs/07-DEPLOYMENT.md)
8. [Frontend API & design contract](docs/08-FRONTEND_API_AND_DESIGN.md)
9. [Test report](docs/09-TEST_REPORT.md)
10. [Detailed project report](docs/10-PROJECT_REPORT.md)
11. [AI rules](CLAUDE.md)

---

## Key Features & Business Rules
- **Authentication & RBAC:** Registration always creates `USER`; `ADMIN` is seeded from environment variables (`AdminSeeder`). Stateless JWT authentication with uniform `ApiError` JSON responses (`{ status, message, requestId }`).
- **Unique Event Codes:** Event codes are normalized to uppercase and enforced unique on both create and update (`409 Conflict` on duplicates).
- **Upcoming Event Search:** Composable JPA `Specification` queries filter upcoming events by `name`, `venue`, `category`, `from`/`to` date range, and `minPrice`/`maxPrice` range.
- **Concurrency-Safe Booking:** `POST /api/events/{id}/book` acquires a `PESSIMISTIC_WRITE` row lock on the event, enforces whole-integer ticket counts (`accept-float-as-int=false`), rejects past/started events or insufficient capacity, and snapshots `totalPrice` at booking time.
- **Owner-Only Cancellation:** Only the booking owner can cancel, only once, and only before `startsAt`, atomically restoring `seatsAvailable`.
- **Observability & Audit Trail:** `RequestIdFilter` assigns/sanitizes `X-Request-Id` into SLF4J MDC and emits secret-free `http_request` logs; `AuditService` records `USER_*`, `EVENT_*`, and `BOOKING_*` actions in `audit_logs` within the business transaction.

---

## API Overview

| Method & Path | Access | Success | Errors |
| --- | --- | --- | --- |
| `GET /api/health` | Public | `200` | — |
| `POST /api/auth/register` | Public | `201` | `400`, `409` |
| `POST /api/auth/login` | Public | `200` | `401` |
| `GET /api/auth/me` | Logged in | `200` | `401` |
| `GET /api/events` | Logged in | `200` | `401` |
| `GET /api/events/search` | Logged in | `200` | `400`, `401` |
| `POST /api/events` | Admin | `201` | `400`, `403`, `409` |
| `PUT /api/events/{id}` | Admin | `200` | `400`, `403`, `404`, `409` |
| `POST /api/events/{id}/add-seats` | Admin | `200` | `400`, `403`, `404` |
| `DELETE /api/events/{id}` | Admin | `204` | `403`, `404`, `409` |
| `POST /api/events/{id}/book` | Logged in | `201` | `400`, `404`, `409` |
| `GET /api/bookings/me` | Logged in | `200` | `401` |
| `POST /api/bookings/{id}/cancel` | Owner | `200` | `403`, `404`, `409` |

Full request/response JSON schemas are documented in [Frontend API & design contract](docs/08-FRONTEND_API_AND_DESIGN.md).

---

## Local Setup

### Prerequisites
- Java 21
- Docker Desktop (for Testcontainers tests or local PostgreSQL)
- PostgreSQL 16+ (via Docker Compose or local PostgreSQL)

### 1. Configure environment variables
Copy `.env.example` to `.env` and fill in your local values:
```bash
cp .env.example .env
```
Required variables: `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET` (32+ bytes), `ALLOWED_ORIGINS`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`.

### 2. Start PostgreSQL (if using Docker Compose)
```bash
docker compose up -d
```

### 3. Run the backend test suite
Runs all 23 integration tests against an isolated PostgreSQL 16 Testcontainers instance (Flyway runs `V1__core.sql` automatically):
```bash
cd backend
./mvnw test        # Windows: .\mvnw.cmd test
```

### 4. Run the backend API locally
Export the variables from `.env` and start Spring Boot (listens on `http://localhost:8080`, CORS allows `https://event-ticket-booking-etb.vercel.app`):
```bash
cd backend
./mvnw spring-boot:run
```

### 5. Docker & Render Deployment
- Multi-stage Docker build: [`backend/Dockerfile`](backend/Dockerfile) + [`backend/docker-entrypoint.sh`](backend/docker-entrypoint.sh) + [`render.yaml`](render.yaml).
- See [Deployment guide](docs/07-DEPLOYMENT.md) for Render Docker Web Service and AWS RDS PostgreSQL setup.

---

## Application Screenshots

All screenshots of the live frontend deployment ([ETB — Event Ticket Booking System](https://event-ticket-booking-etb.vercel.app/)) are stored in [`Screenshot/`](./Screenshot):

### Landing, Authentication & Footer
| Landing Page (`/`) | Home Auth Portal (`/`) |
| --- | --- |
| ![Landing Page](./Screenshot/Landing_Page.png) | ![Home Page](./Screenshot/Home_Page.png) |

| Sign In (`/login`) | Create Account (`/register`) |
| --- | --- |
| ![Sign In](./Screenshot/Sign_In.png) | ![Create Account](./Screenshot/Create_Account.png) |

| Footer |
| --- |
| ![Footer](./Screenshot/Footer.png) |

### Events, Booking & My Bookings
| Events Dashboard (`/events`) | Events Cards & Display |
| --- | --- |
| ![Events Page](./Screenshot/Events_page.png) | ![Events Display](./Screenshot/Events_Display.png) |

| Book Event Tickets Modal | Booking Confirmation |
| --- | --- |
| ![Booking Event Tickets](./Screenshot/Booking_Event_Tickets.png) | ![Booking Confirmation](./Screenshot/Event_Ticket_Booking_Confirmation.png) |

| My Bookings (`/bookings`) |
| --- |
| ![My Bookings](./Screenshot/My_Bookings.png) |

### Admin Console
| Admin Home View | Admin Console (`/admin`) | Create & Update Events |
| --- | --- | --- |
| ![Admin Home Page](./Screenshot/Admin_Home_Page.png) | ![Admin Console](./Screenshot/Admin_Console.png) | ![Create and Update Events](./Screenshot/Create_And_Update_Events_By_Admin.png) |

---

## Test Report
All **23 integration tests** pass against PostgreSQL via Testcontainers (`0` failures, `0` errors, `0` skipped):

| Test Suite | Passed | Failed | Time |
| --- | ---: | ---: | ---: |
| `TicketsApplicationTests` | 1 | 0 | 3.038 s |
| `AuthControllerIntegrationTest` | 4 | 0 | 1.577 s |
| `EventControllerIntegrationTest` | 3 | 0 | 1.259 s |
| `EventSearchIntegrationTest` | 2 | 0 | 0.728 s |
| `BookingIntegrationTest` | 4 | 0 | 2.596 s |
| `SeatsAndCancelIntegrationTest` | 4 | 0 | 2.683 s |
| `LoggingAndAuditIntegrationTest` | 3 | 0 | 32.701 s |
| `HealthAndCorsIntegrationTest` | 2 | 0 | 0.121 s |
| **Total** | **23** | **0** | **52.359 s** |

See the full per-test breakdown in [docs/09-TEST_REPORT.md](docs/09-TEST_REPORT.md).

---

## My AI Usage
- **Tools used:** Google Antigravity (Gemini) for planning, Red-Green-Refactor TDD implementation, debugging, and deployment configuration.
- **How I used them:**
  - Designed the modular feature-package architecture (`auth`, `event`, `booking`, `audit`, `common`), Flyway `V1__core.sql` schema, and `ApiError` contract before writing implementation code.
  - Followed strict Red → Green TDD commits across every module: writing Testcontainers + MockMvc integration tests first, confirming expected failures, and implementing minimal service/domain logic (`Event.reserve`, `Booking.cancel`, JPA Specifications, `RequestIdFilter`, `AuditService`).
  - Verified business rules against a live PostgreSQL 18 database, caught and fixed decimal ticket-count coercion (`accept-float-as-int=false`) via TDD, and set up the multi-stage Docker build, entrypoint URL parser, health endpoint, and CORS rules for Render + Vercel + AWS RDS.
  - Exported session prompt histories in [`prompts/`](prompts/).
- **Reflection on workflow impact:** Using AI in an explicit Red → Green TDD loop accelerated boilerplate and test authoring while keeping every domain invariant verified by real PostgreSQL integration tests. Reviewing AI outputs against edge cases (concurrent seat locking, non-whole ticket counts, secret-free logs, and Render/RDS networking) ensured production readiness and clear ownership of every design decision.
