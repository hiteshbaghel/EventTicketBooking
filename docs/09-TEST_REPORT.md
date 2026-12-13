# Test Report

**Date:** 2026-12-13  
**Suite:** Backend Integration Suite (`backend/mvnw.cmd test`)  
**Database:** PostgreSQL 16 (`postgres:16-alpine` via Testcontainers + Flyway `V1__core.sql`)  
**Result:** **23 passed, 0 failed, 0 errors, 0 skipped** (`BUILD SUCCESS`)

---

## Summary by Test Class

| Test Class | Scope | Tests | Failures | Errors | Skipped | Time |
| --- | --- | ---: | ---: | ---: | ---: | ---: |
| `TicketsApplicationTests` | Spring context, Flyway migration, JPA validation | 1 | 0 | 0 | 0 | 3.038 s |
| `AuthControllerIntegrationTest` | Registration, duplicate email 409, login 200/401, JWT & AdminSeeder | 4 | 0 | 0 | 0 | 1.577 s |
| `EventControllerIntegrationTest` | Admin CRUD, uppercase eventCode uniqueness, non-admin 403 | 3 | 0 | 0 | 0 | 1.259 s |
| `EventSearchIntegrationTest` | Upcoming-only filter, single & combined Specifications, range validation | 2 | 0 | 0 | 0 | 0.728 s |
| `BookingIntegrationTest` | Auth/404, whole-number & seat bounds, past event 409, price snapshot, concurrent booking lock | 4 | 0 | 0 | 0 | 2.596 s |
| `SeatsAndCancelIntegrationTest` | Admin add-seats, `/api/bookings/me`, owner-only cancel, double cancel 409, started event 409 | 4 | 0 | 0 | 0 | 2.683 s |
| `LoggingAndAuditIntegrationTest` | `X-Request-Id` header/error/MDC propagation, `audit_logs` rows, secret-free logs & details | 3 | 0 | 0 | 0 | 32.701 s |
| `HealthAndCorsIntegrationTest` | Public `/api/health`, localhost & Vercel CORS allow, untrusted origin rejection | 2 | 0 | 0 | 0 | 0.121 s |
| **Total** | | **23** | **0** | **0** | **0** | **52.359 s** |

---

## Test Case Breakdown

### 1. `TicketsApplicationTests`
- `contextLoads` (`0.006s`) — Verifies Spring Boot context startup, Flyway schema migration, and Hibernate `ddl-auto=validate` against PostgreSQL.

### 2. `AuthControllerIntegrationTest`
- `registerCreatesUserAndReturnsToken` (`0.192s`) — Verifies `POST /api/auth/register` creates a `USER` and returns a valid JWT.
- `registerDuplicateEmailReturns409` (`0.326s`) — Verifies case-insensitive email uniqueness (`ux_users_email`) returns `409 Conflict` with `ApiError`.
- `loginReturnsTokenOnValidCredentialsAnd401OnFailure` (`0.489s`) — Verifies BCrypt authentication and uniform `401` on invalid credentials.
- `protectedRouteRequiresValidJwtAndSeededAdminCanLogin` (`0.38s`) — Verifies `401` on missing/invalid JWT and seeded `ADMIN` login on `GET /api/auth/me`.

### 3. `EventControllerIntegrationTest`
- `adminCanCreateListUpdateAndDeleteEvent` (`0.69s`) — Verifies full `ADMIN` lifecycle (`POST`, `GET`, `PUT`, `DELETE`) and `404` after deletion.
- `duplicateEventCodeReturns409OnCreateAndUpdate` (`0.308s`) — Verifies uppercase normalization and `409` rejection on duplicate `eventCode` during create and update.
- `nonAdminGets403OnEventMutations` (`0.175s`) — Verifies `ROLE_USER` receives `403 Forbidden` on `POST`, `PUT`, and `DELETE /api/events`.

### 4. `EventSearchIntegrationTest`
- `searchReturnsOnlyUpcomingEventsAndSupportsEachAndCombinedFilters` (`0.419s`) — Verifies past events are excluded and `name`, `venue`, `category`, `from`, `to`, `minPrice`, and `maxPrice` filters work individually and combined.
- `searchRejectsInvalidRangesOrCategoryWith400` (`0.286s`) — Verifies `400 Bad Request` when `from > to`, `minPrice > maxPrice`, or `category` is invalid.

### 5. `BookingIntegrationTest`
- `bookRequiresAuthAndReturns404ForMissingEvent` (`0.21s`) — Verifies `401` without JWT and `404` on unknown event ID.
- `bookRejectsBadCountsAndPastEventsWithoutChangingSeats` (`0.436s`) — Verifies `400` for `0`, `-2`, `{}`, and fractional `1.5` (float-to-int coercion disabled), `409` for exceeding `seatsAvailable` or past events, and unchanged `seatsAvailable`.
- `bookSnapshotsTotalPriceAtBookingTimeAndDecrementsSeats` (`0.529s`) — Verifies `totalPrice = price * tickets` is snapshotted and unaffected by later event price updates.
- `parallelBookRequestsPreventOverbookingWithLock` (`1.367s`) — Verifies 6 concurrent booking requests against 3 seats allow exactly 3 successes (`201`) and 3 conflicts (`409`) via `PESSIMISTIC_WRITE` row locking.

### 6. `SeatsAndCancelIntegrationTest`
- `addSeatsRequiresAdminValidCountAndExistingEvent` (`0.64s`) — Verifies `401`, `403`, `404`, `400` (`0`, `-5`, `{}`), and `200` admin seat addition.
- `myBookingsRequiresAuthAndReturnsOnlyOwnBookings` (`0.707s`) — Verifies `401` without auth and isolation of `GET /api/bookings/me` per user.
- `cancelEnforcesOwnershipAndReturnsSeatsToEvent` (`0.725s`) — Verifies `401`, `404`, `403` for non-owners (including non-owner `ADMIN`), `200 CANCELLED`, and seat restoration.
- `cancelRejectsStartedEventsAndDoubleCancellationWithoutExtraSeats` (`0.58s`) — Verifies `409` on duplicate cancellation and cancellation after `startsAt`, keeping `seatsAvailable` intact.

### 7. `LoggingAndAuditIntegrationTest`
- `requestIdPropagatedInHeadersErrorsAndStructuredLogs` (`0.433s`) — Verifies `X-Request-Id` header/error payload correlation and structured `http_request` logs.
- `auditLogsRecordDomainActionsWithUserAndRequestId` (`5.916s`) — Verifies `audit_logs` rows are persisted with `user_id`, `entity_type`, `entity_id`, `request_id`, and `action` across auth, event, and booking mutations.
- `logsAndAuditDetailsNeverExposeSecrets` (`1.011s`) — Verifies stdout/stderr logs and `audit_logs.details` never contain passwords, JWT tokens, `Bearer` headers, or `JWT_SECRET`.

### 8. `HealthAndCorsIntegrationTest`
- `healthEndpointIsPublicAndReturnsUp` (`0.023s`) — Verifies public `GET /api/health` returns `200 {"status":"UP"}`.
- `corsAllowsLocalAndProductionFrontendOriginsOnly` (`0.051s`) — Verifies CORS preflight allows `http://localhost:5173` and `https://event-ticket-booking-etb.vercel.app`, and rejects untrusted origins with `403`.

---

## How to Reproduce

```powershell
cd backend
.\mvnw.cmd test
```
