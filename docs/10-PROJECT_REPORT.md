# Project Report — Event Ticket Booking System

## 1. Overview

This project is the backend API and deployment setup for an Event Ticket Booking System. Users can register and log in with JWT authentication, browse and filter upcoming events, book tickets with real-time seat checks, and cancel their own bookings before an event starts. Admins can create, update, delete events, and add seats.

All core backend modules (M0–M6), integration tests, and cloud deployment wiring are complete and running in production across a 3-tier cloud stack (**Vercel + Render + AWS RDS PostgreSQL**):
- **Live Frontend (Vercel):** [ETB — Event Ticket Booking System](https://event-ticket-booking-etb.vercel.app/) — Source: [hiteshbaghel/EventTicketBookingFrontend](https://github.com/hiteshbaghel/EventTicketBookingFrontend)
- **Live Backend API (Render):** [https://eventticketbooking-4.onrender.com](https://eventticketbooking-4.onrender.com) — Source: [hiteshbaghel/EventTicketBooking](https://github.com/hiteshbaghel/EventTicketBooking)
- **Database (AWS RDS PostgreSQL):** Managed cloud PostgreSQL instance connected securely over encrypted TLS/SSL (`sslmode=require`)

---

## 2. Tech Stack & Cloud Architecture

- **Frontend (Vercel):** React, Vite, and Tailwind CSS SPA consuming the REST API over HTTPS — maintained in [hiteshbaghel/EventTicketBookingFrontend](https://github.com/hiteshbaghel/EventTicketBookingFrontend)
- **Backend (Render Docker):** Java 21, Spring Boot 4.2.0 (`spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`, `spring-boot-starter-security`, `spring-boot-starter-validation`) — maintained in [hiteshbaghel/EventTicketBooking](https://github.com/hiteshbaghel/EventTicketBooking)
- **Authentication & API Security:** Stateless JWT (`jjwt` 0.12.6) with `BCryptPasswordEncoder`, role-based access control (`USER`, `ADMIN`), and strict CORS locked to `https://event-ticket-booking-etb.vercel.app`
- **Database & Migrations (AWS RDS PostgreSQL):** Managed PostgreSQL on AWS RDS in production (with Testcontainers `postgres:16-alpine` for tests), Flyway (`V1__core.sql`) for schema definition, HikariCP connection pooling, and Hibernate (`ddl-auto=validate`) for strict schema validation
- **Testing:** JUnit 5, AssertJ, Spring `MockMvc`, Testcontainers PostgreSQL, and Spring Boot `OutputCaptureExtension`
- **Logging & Audit:** SLF4J with MDC request correlation (`X-Request-Id`), structured request/error logs, and a PostgreSQL `audit_logs` table
- **Containerization & End-to-End Cloud Security:** Multi-stage Alpine Docker build (`eclipse-temurin:21-jdk-alpine` / `21-jre-alpine`) on Render connected to Vercel over HTTPS and to AWS RDS PostgreSQL over mandatory TLS/SSL encryption (`?sslmode=require`), backed by GitHub Actions CI

```text
Vercel (React + Tailwind SPA) ──[HTTPS + CORS + JWT]──► Render (Spring Boot Docker API) ──[JDBC + TLS/SSL (?sslmode=require)]──► AWS RDS (PostgreSQL)
```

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
- **Production Runtime & Secure Cloud Sharing:** The Docker image runs as a non-root user with container-aware JVM memory limits, exposes public `/api/health` and `/api/ping` endpoints (with a 10-minute keep-alive self-ping scheduler), disables Flyway in the production container (`FLYWAY_ENABLED=false`) to connect directly to the existing AWS RDS schema, encrypts all database traffic over the internet via AWS RDS TLS/SSL (`?sslmode=require`), and restricts CORS exclusively to the Vercel frontend (`https://event-ticket-booking-etb.vercel.app`).

---

## 4. Current Status & Remaining Parts

### Completed
- **M0–M6 Backend:** Auth & RBAC, Event CRUD, multi-filter Search, concurrent Booking with price snapshotting, Add Seats, My Bookings, Owner-Only Cancellation, Structured Logs, and Audit Trail.
- **Verification:** 23 / 23 automated integration tests pass (`0` failures, `0` errors, `0` skipped); live end-to-end checks passed against PostgreSQL for all 5 business rules.
- **Deployment:** Backend Docker image live on Render ([https://eventticketbooking-4.onrender.com](https://eventticketbooking-4.onrender.com), [backend repo](https://github.com/hiteshbaghel/EventTicketBooking)), managed PostgreSQL database running on AWS RDS over mandatory TLS/SSL (`sslmode=require`), and frontend live on Vercel ([ETB — Event Ticket Booking System](https://event-ticket-booking-etb.vercel.app/), [frontend repo](https://github.com/hiteshbaghel/EventTicketBookingFrontend)).
- **UI Screenshots:** 13 end-to-end UI screenshots captured from the live application and stored in [`Screenshot/`](../Screenshot/).

### Remaining Parts
- **Frontend Repository Separation (M7):** The React + Tailwind frontend lives in its own dedicated repository ([hiteshbaghel/EventTicketBookingFrontend](https://github.com/hiteshbaghel/EventTicketBookingFrontend)) and deploys independently on Vercel rather than inside this backend repository.
- **Expanded CI/CD (M8):** GitHub Actions currently runs backend tests (`./mvnw test`); frontend CI checks and automated deploy triggers are not part of the workflow file yet.
- **Submission Assets (M9):** UI screenshots are complete in [`Screenshot/`](../Screenshot/); JaCoCo coverage plugin configuration is not present in `pom.xml` yet.
- **Mock Payment Module (M10 — Post-Core Stretch):** The planned `V2__payments.sql` migration (`payments` table), `PaymentGateway` interface and mock implementation, separate-transaction failure audit logging (`REQUIRES_NEW`), and payment refund handling on booking cancellation have not been implemented yet.

---

## 5. Application Screenshots ([`Screenshot/`](../Screenshot/))

| Landing Page | Home Page | Events Display |
| :---: | :---: | :---: |
| ![Landing Page](../Screenshot/Landing_Page.png) | ![Home Page](../Screenshot/Home_Page.png) | ![Events Display](../Screenshot/Events_Display.png) |

| Sign In | Booking Event Tickets | Booking Confirmation |
| :---: | :---: | :---: |
| ![Sign In](../Screenshot/Sign_In.png) | ![Booking Event Tickets](../Screenshot/Booking_Event_Tickets.png) | ![Event Ticket Booking Confirmation](../Screenshot/Event_Ticket_Booking_Confirmation.png) |

| My Bookings | Admin Console | Create & Update Events |
| :---: | :---: | :---: |
| ![My Bookings](../Screenshot/My_Bookings.png) | ![Admin Console](../Screenshot/Admin_Console.png) | ![Create And Update Events By Admin](../Screenshot/Create_And_Update_Events_By_Admin.png) |

All 13 screenshots (`Landing_Page.png`, `Home_Page.png`, `Events_page.png`, `Events_Display.png`, `Footer.png`, `Create_Account.png`, `Sign_In.png`, `Booking_Event_Tickets.png`, `Event_Ticket_Booking_Confirmation.png`, `My_Bookings.png`, `Admin_Home_Page.png`, `Admin_Console.png`, `Create_And_Update_Events_By_Admin.png`) are available in [`Screenshot/`](../Screenshot/) and embedded in full in [`README.md`](../README.md#screenshots).
