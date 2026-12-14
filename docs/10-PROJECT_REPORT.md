# Project Report — Event Ticket Booking System

## 1. Overview

This project is the backend API and deployment setup for an Event Ticket Booking System. Users can register and log in with JWT authentication, browse and filter upcoming events, book tickets with real-time seat checks, and cancel their own bookings before an event starts. Admins can create, update, delete events, and add seats.

All core backend modules (M0–M6), integration tests, and cloud deployment wiring are complete and running in production across Render (backend), AWS RDS PostgreSQL (database), and Vercel (frontend):
- **Live Frontend (Vercel):** [ETB — Event Ticket Booking System](https://event-ticket-booking-etb.vercel.app/)
- **Live Backend API (Render):** [https://eventticketbooking-4.onrender.com](https://eventticketbooking-4.onrender.com)

---

## 2. Tech Stack

- **Language & Framework:** Java 21, Spring Boot 4.2.0 (`spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`, `spring-boot-starter-security`, `spring-boot-starter-validation`)
- **Authentication:** Stateless JWT (`jjwt` 0.12.6) with `BCryptPasswordEncoder` and role-based access control (`USER`, `ADMIN`)
- **Database & Migrations:** PostgreSQL (Testcontainers 16-alpine for tests, AWS RDS PostgreSQL in production), Flyway (`V1__core.sql`) for local/test schema setup, Hibernate (`ddl-auto=validate`) for strict schema validation
- **Testing:** JUnit 5, AssertJ, Spring `MockMvc`, Testcontainers PostgreSQL, and Spring Boot `OutputCaptureExtension`
- **Logging & Audit:** SLF4J with MDC request correlation (`X-Request-Id`), structured request/error logs, and a PostgreSQL `audit_logs` table
- **Containerization & Hosting:** Multi-stage Alpine Docker build (`eclipse-temurin:21-jdk-alpine` / `21-jre-alpine`) on Render, managed PostgreSQL on AWS RDS over TLS, React + Tailwind frontend hosted on Vercel, and GitHub Actions CI for automated backend tests

---

## 3. Approach & Design Decisions

### Test-Driven Development (Red → Green → Refactor)
Each backend module was built test-first against a real PostgreSQL container via Testcontainers and `MockMvc`, rather than mocking repositories or using an in-memory database like H2. For every feature and bugfix, a failing integration test (`test:` commit) was verified before writing the implementation (`feat:` / `fix:` commit), resulting in 23 passing integration tests across 8 test classes.

### Architecture & SOLID Structure
The codebase is organized by feature (`auth`, `event`, `booking`, `audit`, `common`) using a strict `Controller → Service → Repository` flow:
- **Controllers** handle HTTP routing, Bean Validation (`@Valid`), and method-level role guards (`@PreAuthorize`).
- **Services** manage transactions, business rules, and ownership checks.
- **Domain Entities** (`Event`, `Booking`) enforce core invariants directly (`reserve`, `addSeats`, `cancel`), keeping state transitions out of controllers.
- **DTOs** use immutable Java `record` types so database entities are never exposed directly at the API boundary.
- **Search Filters** use composable JPA `Specification` predicates (`EventSpecifications`), allowing new filters to be added without changing the base query logic.
- **Interfaces & Time Injection** (`TokenIssuer`, `TokenVerifier`, `java.time.Clock`) decouple token generation and time-dependent checks from business logic.

### Concurrency, Validation & Security
- **Overbooking & Cancellation Safety:** Booking, adding seats, and cancelling acquire `PESSIMISTIC_WRITE` (`SELECT ... FOR UPDATE`) row locks inside `@Transactional` methods. Concurrent requests serialize at the database row level, verified by a parallel booking test (6 concurrent threads competing for 3 seats).
- **Financial & Time Precision:** Prices and snapshotted `totalPrice` values use `BigDecimal`; all timestamps use UTC `Instant`.
- **Whole-Number Ticket Counts:** Jackson float-to-integer coercion is disabled (`accept-float-as-int=false`) so decimal payloads such as `1.5` return `400 Bad Request` instead of being truncated.
- **Case-Insensitive Uniqueness:** User emails use a lowercase unique index (`ux_users_email`), and `eventCode` values are normalized to uppercase before uniqueness checks.
- **Error Handling & Observability:** `GlobalExceptionHandler` and `SecurityConfig` return a consistent `{ status, message, requestId }` payload on all errors. `RequestIdFilter` propagates `X-Request-Id` into MDC and logs request metadata without headers or bodies, while `AuditService` writes audit records inside the active transaction so failed or rolled-back operations do not leave stray audit rows.
- **Production Runtime:** The Docker image runs as a non-root user with container-aware JVM memory limits, exposes public `/api/health` and `/api/ping` endpoints (with a 10-minute keep-alive self-ping scheduler), disables Flyway in the production container (`FLYWAY_ENABLED=false`) to connect directly to the existing AWS RDS schema, and restricts CORS to the deployed Vercel frontend (`https://event-ticket-booking-etb.vercel.app`).

---

## 4. Current Status & Remaining Parts

### Completed
- **M0–M6 Backend:** Auth & RBAC, Event CRUD, multi-filter Search, concurrent Booking with price snapshotting, Add Seats, My Bookings, Owner-Only Cancellation, Structured Logs, and Audit Trail.
- **Verification:** 23 / 23 automated integration tests pass (`0` failures, `0` errors, `0` skipped); live end-to-end checks passed against PostgreSQL for all 5 business rules.
- **Deployment:** Backend Docker image live on Render ([https://eventticketbooking-4.onrender.com](https://eventticketbooking-4.onrender.com)), database running on AWS RDS PostgreSQL over TLS, and frontend live on Vercel ([ETB — Event Ticket Booking System](https://event-ticket-booking-etb.vercel.app/)).

### Remaining Parts
- **Frontend Source & Tests in This Repository (M7):** The React + Tailwind frontend is built and deployed separately on Vercel, so its source files and Vitest/React Testing Library suite are not stored in this repository.
- **Expanded CI/CD (M8):** GitHub Actions currently runs backend tests (`./mvnw test`); frontend CI checks and automated deploy triggers are not part of the workflow file yet.
- **Submission Assets (M9):** UI screenshots are not yet added to the repository, and JaCoCo coverage plugin configuration is not present in `pom.xml`.
- **Mock Payment Module (M10 — Post-Core Stretch):** The planned `V2__payments.sql` migration (`payments` table), `PaymentGateway` interface and mock implementation, separate-transaction failure audit logging (`REQUIRES_NEW`), and payment refund handling on booking cancellation have not been implemented yet.
