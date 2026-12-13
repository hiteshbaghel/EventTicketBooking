# Detailed Project Report — Event Ticket Booking System

**Repository:** `EventTicketBooking` (`com.hitesh.tickets`)  
**Current Branch / Commit Baseline:** `main` (`6b45009`)  
**Test Suite Status:** 23 / 23 integration tests passing (`0` failures, `0` errors, `0` skipped)

---

## 1. Tech Stack

### Backend & Core Libraries ([`backend/pom.xml`](../backend/pom.xml))
| Layer | Technology / Library | Version / Detail | Purpose |
| --- | --- | --- | --- |
| Language & Runtime | Java | 21 | Records, switch expressions, modern standard library |
| Framework | Spring Boot | 4.2.0 (`spring-boot-starter-parent`) | Auto-configuration, DI, embedded Tomcat |
| Web / REST | `spring-boot-starter-webmvc` | Spring Boot managed | REST controllers, JSON serialization (Jackson 3), servlet filters |
| Security | `spring-boot-starter-security` | Spring Boot managed | Stateless filter chain, `@EnableMethodSecurity` (`@PreAuthorize`), `BCryptPasswordEncoder` |
| JWT | `io.jsonwebtoken:jjwt-{api,impl,jackson}` | 0.12.6 | HMAC-SHA token signing and verification |
| Persistence / ORM | `spring-boot-starter-data-jpa` | Spring Boot managed | Spring Data repositories, JPA `Specification` queries, `@Lock(PESSIMISTIC_WRITE)` |
| Validation | `spring-boot-starter-validation` | Spring Boot managed | Jakarta Bean Validation (`@NotBlank`, `@Email`, `@Min`, `@DecimalMin`, `@Size`) |
| Schema Migrations | `spring-boot-starter-flyway` + `flyway-database-postgresql` | Spring Boot managed | Versioned DDL in dev/test (`V1__core.sql`); toggleable via `FLYWAY_ENABLED` |
| Database Driver | `org.postgresql:postgresql` | Runtime | PostgreSQL JDBC connectivity (including TLS `sslmode=require`) |

### Testing Stack
| Tool | Role |
| --- | --- |
| JUnit 5 + AssertJ | Integration test assertions and concurrent thread verification |
| Spring `MockMvc` | Full HTTP → Security filter → Controller → Service → Repository → DB testing |
| Testcontainers (`postgres:16-alpine`) | Real PostgreSQL container per test run (no H2 / in-memory DB substitutions) |
| Spring Boot `OutputCaptureExtension` | Captures real stdout/stderr logs to verify `requestId` format and secret redaction |

### Database, Frontend & Cloud Infrastructure
| Component | Technology | Notes |
| --- | --- | --- |
| Database (Tests / Local) | PostgreSQL 16 (Testcontainers / Docker Compose) & PostgreSQL 18 (local) | Relational schema with check constraints, case-insensitive email index, foreign keys |
| Database (Production) | AWS RDS PostgreSQL 18 (`database-2.cojyue66q7wr.us-east-1.rds.amazonaws.com:5432/postgres`) | TLS (`sslmode=require`), Hibernate `ddl-auto=validate`, `FLYWAY_ENABLED=false` in prod container |
| Backend Hosting | Render (Docker Web Service via [`backend/Dockerfile`](../backend/Dockerfile)) | Multi-stage Alpine JDK/JRE build, non-root `app` user, `/api/health` liveness check |
| Frontend Hosting | Vercel ([https://event-ticket-booking-etb.vercel.app](https://event-ticket-booking-etb.vercel.app)) | Separate React + Tailwind SPA consuming the backend API |
| CI Pipeline | GitHub Actions ([`.github/workflows/ci.yml`](../.github/workflows/ci.yml)) | Runs `./mvnw test` on every push and PR to `main` |

---

## 2. Architecture & Engineering Approach

### 2.1 Strict TDD (Red → Green → Refactor)
Every backend module and bugfix followed a documented **Red → Green** cycle in Git:
1. **Red (`test:` commit):** Write failing Testcontainers + MockMvc integration tests asserting exact HTTP statuses, `ApiError` fields, DB state, concurrency invariants, or log output.
2. **Green (`feat:` / `fix:` commit):** Implement the minimal domain/service/controller code to pass the entire suite (`./mvnw test`).

Verified TDD milestone pairs in Git:
- **M0 Setup (`161e620` → `e5a9b61`, `52f14f9`):** Failing `contextLoads` → Flyway `V1__core.sql` + Testcontainers + Docker Compose + CI.
- **M1 Auth (`fc86e70` → `bef5dae`, `95193c2` → `e3b18f2`, `d2f5be5` → `da4db8d`, `88abad6` → `c37a812`):** Register, duplicate email `409`, login `200`/`401`, JWT filter, `AdminSeeder`, `401`/`403` `ApiError`.
- **M2 Events (`19811b3` → `d398d2f`):** Admin CRUD, uppercase `eventCode` uniqueness, `403` for `USER`.
- **M3 Search (`ba1902a` → `efea06c`):** Upcoming-only + 7 composable `EventSpecifications` filters + `400` range validation.
- **M4 Booking (`e4ccc1e` → `52dd7a7`):** Seat/past-event rules, `totalPrice` snapshot, `PESSIMISTIC_WRITE` concurrency test.
- **M5 Seats & Cancel (`2c06523` → `48cdd80`):** `add-seats`, `/api/bookings/me`, owner-only pre-start single cancellation.
- **M6 Logs (`2bc48ea` → `97b7a98`):** `X-Request-Id` MDC + structured `http_request` logs, `AuditService` + `audit_logs`, secret-free verification.
- **Whole-Number Fix (`0c9bd16` → `2ea2a6a`):** Caught `{"tickets": 1.5}` truncating to `1` during live DB testing; added Red test → disabled Jackson `accept-float-as-int`.
- **Health & CORS (`a1b3c79` → `e1fbe67`, `c8cc0d0` → `9e64229`):** Public `/api/health` and Vercel origin allowlist.

### 2.2 SOLID & Package-by-Feature Design
- **Package by feature:** `com.hitesh.tickets.{auth,event,booking,audit,common}` cleanly isolates each domain.
- **Layered separation (SRP):**
  - *Controllers* (`AuthController`, `EventController`, `BookingController`, `HealthController`) handle HTTP routing, `@Valid` binding, and `@PreAuthorize` checks.
  - *Services* (`AuthService`, `EventService`, `BookingService`, `AuditService`) own transactions, orchestration, and authorization checks (such as booking ownership).
  - *Domain entities* (`Event`, `Booking`) encapsulate state invariants (`Event.reserve`, `Event.addSeats`, `Event.updateDetails`, `Booking.confirm`, `Booking.cancel`).
  - *Repositories* (`UserRepository`, `EventRepository`, `BookingRepository`, `AuditLogRepository`) handle PostgreSQL queries and locking.
- **Open/Closed Search (`EventSpecifications`):** Adding a new search filter adds a new `Specification` predicate without rewriting core query logic.
- **Interface & Time Abstraction (ISP / DIP):** `TokenIssuer`, `TokenVerifier`, and injected `java.time.Clock` decouple JWT mechanics and time from business rules.
- **DTO Boundary:** Immutable Java `record` DTOs (`RegisterRequest`, `LoginRequest`, `AuthResponse`, `MeResponse`, `EventRequest`, `EventResponse`, `EventSearchFilter`, `AddSeatsRequest`, `BookRequest`, `BookingResponse`, `ApiError`) ensure JPA entities are never exposed directly over HTTP.

### 2.3 Concurrency, Data Integrity & Security Decisions
- **Preventing Overbooking & Double Seat Returns:** `EventRepository.findByIdForUpdate` and `BookingRepository.findByIdForUpdate` issue `PESSIMISTIC_WRITE` (`SELECT ... FOR UPDATE`) locks inside `@Transactional` methods, serializing concurrent bookings and cancellations.
- **Money & Time Precision:** All monetary values use `BigDecimal` (`NUMERIC(10,2)` / `NUMERIC(12,2)`); all timestamps use UTC `Instant` (`TIMESTAMPTZ`).
- **Whole-Number Enforcement:** `spring.jackson.deserialization.accept-float-as-int=false` prevents Jackson from silently coercing `1.5` into `1` on integer fields (`tickets`, `seats`, `seatsAvailable`).
- **Uniform Error Contract:** `GlobalExceptionHandler` and `SecurityConfig` (`authenticationEntryPoint` / `accessDeniedHandler`) both emit `ApiError(status, message, requestId)` without leaking stack traces or SQL constraint details.
- **Observability Without Secret Leaks:** `RequestIdFilter` sanitizes/caps `X-Request-Id` (max 40 chars), puts `requestId` in SLF4J MDC, logs only `method`, `path`, `status`, `durationMs`, and `requestId` (never headers or request/response bodies), and `AuditService` joins the caller's `@Transactional` boundary so rolled-back operations never leave phantom audit rows.
- **Production Container Strategy:** [`backend/Dockerfile`](../backend/Dockerfile) uses a two-stage Alpine build (`eclipse-temurin:21-jdk-alpine` → `eclipse-temurin:21-jre-alpine`), runs as non-root `app`, caps JVM RAM (`-XX:MaxRAMPercentage=75.0 -XX:+UseSerialGC`), sets `FLYWAY_ENABLED=false` to connect directly to AWS RDS, and [`docker-entrypoint.sh`](../backend/docker-entrypoint.sh) converts `postgresql://` URLs to JDBC with `?sslmode=require` if `DATABASE_URL` is supplied.

---

## 3. Current Completion vs. Remaining Parts

### Completed
| Area | Status | Notes |
| --- | --- | --- |
| M0–M6 Backend Core & Logs | **Complete** | All 13 endpoints implemented, 23 Testcontainers integration tests passing |
| Live Local & AWS RDS Verification | **Complete** | Auth, Event, Booking, Cancel, Audit, and all 5 business rules verified against live PostgreSQL |
| Production Cloud Deployment | **Complete** | Backend on Render (Docker), DB on AWS RDS (`database-2`), Frontend live on Vercel |
| Documentation & Prompt Logs | **Complete** | Docs `01`–`09`, `README.md`, and `prompts/` committed to `main` |

### Remaining Parts
1. **M7 Frontend Source & Tests in Repository (if single-repo submission is required):**
   - The React + Tailwind SPA was developed separately and is live at `https://event-ticket-booking-etb.vercel.app`.
   - `frontend/` source code and Vitest + React Testing Library tests (forms, disabled `Book` button for sold-out/started events, cancel flow, admin route guards) are **not** inside this repository (`d:\ETB\ETB`). Either add/link the frontend repo in `README.md` or copy the `frontend/` project + tests here before final kata submission.
2. **M8 CI/CD Completeness:**
   - [`.github/workflows/ci.yml`](../.github/workflows/ci.yml) currently runs backend tests (`./mvnw test`) only. Automated frontend build/test CI and automated deploy-after-test hooks remain optional/manual.
3. **M9 Submission Checklist Items:**
   - **UI Screenshots:** `README.md` currently has a placeholder under `## Screenshots`; capture screenshots of the live Vercel app (`Login`, `Events Dashboard`, `Search`, `My Bookings`, `Admin`) and add them under `docs/screenshots/`.
   - **Current Session Prompt Transcript:** Export and commit this latest session's prompt log into `prompts/` (redacting any database passwords or credentials before committing).
   - **Code Coverage Report (optional):** [`docs/05-TDD_AND_DESIGN.md`](05-TDD_AND_DESIGN.md) mentions JaCoCo, which is not yet configured in [`backend/pom.xml`](../backend/pom.xml) if percentage coverage metrics are requested.
4. **M10 Payments Module (Post-Core Stretch Goal in [`docs/06-EXECUTION_PLAN.md`](06-EXECUTION_PLAN.md)):**
   - **Not implemented yet:**
     - `V2__payments.sql` migration (`payments` table: `booking_id`, `amount`, `status` `SUCCESS`/`REFUNDED`, `reference`, `refunded_at`).
     - `PaymentGateway` Strategy interface + mock payment gateway implementation.
     - Failed payment rollback of booking + `REQUIRES_NEW` audit log recording in `AuditService`.
     - Marking `payments.status = 'REFUNDED'` on booking cancellation.
5. **Production Security Hardening Follow-up:**
   - Rotate the AWS RDS `database-2` master password (and any shared admin/Render passwords) since credentials were shared in chat/screenshots, and ensure Security Group `sg-06d3a02253ba5c0ce` restricts inbound port `5432` to Render's outbound IPs rather than `0.0.0.0/0` where feasible.
